import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Network, ArrowRight } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { extractApiError } from '../api/client';
import { UserRole } from '../types/api';

const loginSchema = z.object({
  username: z.string().min(1, 'Username is required'),
  password: z.string().min(1, 'Password is required'),
});

type LoginForm = z.infer<typeof loginSchema>;

function defaultRouteForRole(role: UserRole): string {
  if (role === 'ADMIN') return '/admin/plans';
  if (role === 'STAFF') return '/staff';
  return '/';
}

export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<LoginForm>({
    resolver: zodResolver(loginSchema),
  });

  const onSubmit = async (data: LoginForm) => {
    setServerError(null);
    try {
      const user = await login(data.username, data.password);
      navigate(defaultRouteForRole(user.role), { replace: true });
    } catch (err) {
      const parsed = extractApiError(err);
      setServerError(parsed.status === 401 ? 'Invalid username or password.' : parsed.message);
    }
  };

  const fillDemo = (username: string, password: string) => {
    setValue('username', username);
    setValue('password', password);
  };

  return (
    <div className="min-h-screen bg-[#FAFAFA] flex flex-col justify-center items-center p-6">
      <div className="max-w-sm w-full bg-white border border-divider rounded-md p-8 space-y-6">
        <div className="space-y-2">
          <div className="flex items-center space-x-2">
            <Network className="w-5 h-5 text-[#0A0A0A]" strokeWidth={1.5} />
            <span className="font-semibold text-sm tracking-tight uppercase">Noida Fibre</span>
          </div>
          <h1 className="text-xl font-semibold tracking-tight text-[#0A0A0A]">Sign in to portal</h1>
          <p className="text-xs text-neutral-500">
            Access subscriber plans, NOC complaint triage, or circle administration.
          </p>
        </div>

        {serverError && (
          <div role="alert" className="p-3 bg-red-50 border border-red-200 rounded text-xs text-red-800">
            {serverError}
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div className="space-y-1">
            <label htmlFor="username" className="block text-xs font-medium text-neutral-700">
              Username
            </label>
            <input
              id="username"
              type="text"
              autoComplete="username"
              {...register('username')}
              className="w-full px-3 py-2 text-xs border border-divider rounded focus:outline-none focus:border-brand"
            />
            {errors.username && <p className="text-[11px] text-red-600">{errors.username.message}</p>}
          </div>

          <div className="space-y-1">
            <label htmlFor="password" className="block text-xs font-medium text-neutral-700">
              Password
            </label>
            <input
              id="password"
              type="password"
              autoComplete="current-password"
              {...register('password')}
              className="w-full px-3 py-2 text-xs border border-divider rounded focus:outline-none focus:border-brand"
            />
            {errors.password && <p className="text-[11px] text-red-600">{errors.password.message}</p>}
          </div>

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full flex items-center justify-center space-x-2 bg-brand hover:bg-brand-hover disabled:opacity-50 text-white text-xs font-medium py-2.5 rounded transition-colors duration-150"
          >
            <span>{isSubmitting ? 'Authenticating...' : 'Sign in'}</span>
            <ArrowRight className="w-3.5 h-3.5" strokeWidth={1.5} />
          </button>
        </form>

        {/* Demo Account Quick Fill */}
        <div className="pt-4 border-t border-divider space-y-2">
          <div className="text-[10px] font-mono uppercase tracking-wider text-neutral-400">
            Demo Credentials
          </div>
          <div className="grid grid-cols-3 gap-2">
            <button
              type="button"
              onClick={() => fillDemo('user', 'user123')}
              className="px-2 py-1.5 text-[11px] font-mono border border-divider rounded hover:bg-neutral-50"
            >
              USER
            </button>
            <button
              type="button"
              onClick={() => fillDemo('staff', 'staff123')}
              className="px-2 py-1.5 text-[11px] font-mono border border-divider rounded hover:bg-neutral-50"
            >
              STAFF
            </button>
            <button
              type="button"
              onClick={() => fillDemo('admin', 'admin123')}
              className="px-2 py-1.5 text-[11px] font-mono border border-divider rounded hover:bg-neutral-50"
            >
              ADMIN
            </button>
          </div>
        </div>

        <div className="text-xs text-neutral-500">
          New subscriber?{' '}
          <Link to="/register" className="text-brand hover:underline font-medium">
            Create an account
          </Link>
        </div>
      </div>
    </div>
  );
}
