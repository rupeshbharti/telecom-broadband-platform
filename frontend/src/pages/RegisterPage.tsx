import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Network } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { extractApiError } from '../api/client';

const registerSchema = z.object({
  username: z.string().min(3, 'Minimum 3 characters').max(50),
  password: z.string().min(8, 'Minimum 8 characters'),
  fullName: z.string().min(2, 'Full name is required').max(100),
  mobile: z.string().regex(/^[6-9]\d{9}$/, 'Enter a valid 10-digit Indian mobile number'),
  email: z.string().email('Invalid email').optional().or(z.literal('')),
  circleCode: z.string().min(2, 'Select a circle'),
});

type RegisterForm = z.infer<typeof registerSchema>;

export function RegisterPage() {
  const { register: registerUser } = useAuth();
  const navigate = useNavigate();
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterForm>({
    resolver: zodResolver(registerSchema),
    defaultValues: { circleCode: 'UPE' },
  });

  const onSubmit = async (data: RegisterForm) => {
    setServerError(null);
    try {
      await registerUser({
        ...data,
        email: data.email || undefined,
      });
      navigate('/', { replace: true });
    } catch (err) {
      setServerError(extractApiError(err).message);
    }
  };

  return (
    <div className="min-h-screen bg-[#FAFAFA] flex flex-col justify-center items-center p-6">
      <div className="max-w-md w-full bg-white border border-divider rounded-md p-8 space-y-6">
        <div className="space-y-2">
          <div className="flex items-center space-x-2">
            <Network className="w-5 h-5 text-[#0A0A0A]" strokeWidth={1.5} />
            <span className="font-semibold text-sm tracking-tight uppercase">Noida Fibre</span>
          </div>
          <h1 className="text-xl font-semibold tracking-tight text-[#0A0A0A]">Register subscriber account</h1>
          <p className="text-xs text-neutral-500">
            Link your mobile number or create a new prepaid broadband profile.
          </p>
        </div>

        {serverError && (
          <div role="alert" className="p-3 bg-red-50 border border-red-200 rounded text-xs text-red-800">
            {serverError}
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-3.5">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1">
              <label htmlFor="reg-username" className="block text-xs font-medium text-neutral-700">Username</label>
              <input id="reg-username" {...register('username')} className="w-full px-3 py-2 text-xs border border-divider rounded" />
              {errors.username && <p className="text-[11px] text-red-600">{errors.username.message}</p>}
            </div>
            <div className="space-y-1">
              <label htmlFor="reg-password" className="block text-xs font-medium text-neutral-700">Password</label>
              <input id="reg-password" type="password" {...register('password')} className="w-full px-3 py-2 text-xs border border-divider rounded" />
              {errors.password && <p className="text-[11px] text-red-600">{errors.password.message}</p>}
            </div>
          </div>

          <div className="space-y-1">
            <label htmlFor="reg-fullname" className="block text-xs font-medium text-neutral-700">Full Name</label>
            <input id="reg-fullname" {...register('fullName')} className="w-full px-3 py-2 text-xs border border-divider rounded" />
            {errors.fullName && <p className="text-[11px] text-red-600">{errors.fullName.message}</p>}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1">
              <label htmlFor="reg-mobile" className="block text-xs font-medium text-neutral-700">Mobile (10 digits)</label>
              <input id="reg-mobile" {...register('mobile')} className="w-full px-3 py-2 text-xs border border-divider rounded font-mono" />
              {errors.mobile && <p className="text-[11px] text-red-600">{errors.mobile.message}</p>}
            </div>
            <div className="space-y-1">
              <label htmlFor="reg-circle" className="block text-xs font-medium text-neutral-700">Telecom Circle</label>
              <select id="reg-circle" {...register('circleCode')} className="w-full px-3 py-2 text-xs border border-divider rounded bg-white">
                <option value="DEL">DEL — Delhi NCR</option>
                <option value="UPE">UPE — UP East</option>
                <option value="UPW">UPW — UP West</option>
                <option value="HR">HR — Haryana</option>
              </select>
            </div>
          </div>

          <div className="space-y-1">
            <label htmlFor="reg-email" className="block text-xs font-medium text-neutral-700">Email (optional)</label>
            <input id="reg-email" type="email" {...register('email')} className="w-full px-3 py-2 text-xs border border-divider rounded" />
            {errors.email && <p className="text-[11px] text-red-600">{errors.email.message}</p>}
          </div>

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full bg-brand hover:bg-brand-hover disabled:opacity-50 text-white text-xs font-medium py-2.5 rounded transition-colors duration-150"
          >
            {isSubmitting ? 'Creating account...' : 'Create subscriber account'}
          </button>
        </form>

        <div className="text-xs text-neutral-500">
          Already registered?{' '}
          <Link to="/login" className="text-brand hover:underline font-medium">
            Sign in
          </Link>
        </div>
      </div>
    </div>
  );
}
