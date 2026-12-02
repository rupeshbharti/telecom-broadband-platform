import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { adminApi } from '../../api/endpoints';
import { extractApiError } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { StatusBadge } from '../../components/common/StatusBadge';
import { formatIST } from '../../utils/format';

export function AdminUsersPage() {
  const { user: currentUser } = useAuth();
  const { showToast } = useToast();
  const queryClient = useQueryClient();

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState('STAFF');

  const { data: usersPage, isLoading } = useQuery({
    queryKey: ['admin', 'users'],
    queryFn: () => adminApi.listUsers({ size: 50 }),
  });

  const createMutation = useMutation({
    mutationFn: () => adminApi.createUser({ username, password, role }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'users'] });
      setUsername('');
      setPassword('');
      showToast('User created.', 'success');
    },
    onError: (err) => {
      const p = extractApiError(err);
      showToast(p.message, 'error', p.requestId);
    },
  });

  const updateMutation = useMutation({
    mutationFn: ({ id, nextRole, enabled }: { id: number; nextRole: string; enabled: boolean }) =>
      adminApi.updateUser(id, { role: nextRole, enabled }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'users'] });
      showToast('User updated.', 'success');
    },
    onError: (err) => {
      const p = extractApiError(err);
      showToast(p.message, 'error', p.requestId);
    },
  });

  return (
    <div className="space-y-6">
      <div className="border-b border-divider pb-4">
        <h1 className="text-2xl font-semibold tracking-tight">Users & Role Management</h1>
        <p className="text-xs text-neutral-500 mt-1">
          Provision staff/admin accounts and manage access. Self-demotion and self-disable are blocked.
        </p>
      </div>

      <div className="bg-white border border-divider rounded p-4 flex flex-wrap gap-2 text-xs">
        <input placeholder="Username" value={username} onChange={(e) => setUsername(e.target.value)} className="px-3 py-1.5 border border-divider rounded" />
        <input type="password" placeholder="Password (min 8 chars)" value={password} onChange={(e) => setPassword(e.target.value)} className="px-3 py-1.5 border border-divider rounded" />
        <select value={role} onChange={(e) => setRole(e.target.value)} className="px-3 py-1.5 border border-divider rounded bg-white font-mono">
          <option value="USER">USER</option>
          <option value="STAFF">STAFF</option>
          <option value="ADMIN">ADMIN</option>
        </select>
        <button
          type="button"
          disabled={!username || password.length < 8 || createMutation.isPending}
          onClick={() => createMutation.mutate()}
          className="bg-brand hover:bg-brand-hover disabled:opacity-50 text-white font-medium px-3.5 py-1.5 rounded"
        >
          Create user
        </button>
      </div>

      <div className="bg-white border border-divider rounded overflow-x-auto">
        <table className="w-full text-left border-collapse text-xs">
          <thead>
            <tr className="border-b border-divider bg-neutral-50 font-mono text-[11px] text-neutral-500 uppercase">
              <th className="py-3 px-4">ID</th>
              <th className="py-3 px-4">Username</th>
              <th className="py-3 px-4">Role</th>
              <th className="py-3 px-4">Status</th>
              <th className="py-3 px-4">Created (IST)</th>
              <th className="py-3 px-4 text-right">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-divider">
            {isLoading ? (
              <tr><td colSpan={6} className="p-6 font-mono text-neutral-400">LOADING USERS...</td></tr>
            ) : (
              usersPage?.content.map((u) => {
                const isSelf = u.id === currentUser?.id;
                return (
                  <tr key={u.id}>
                    <td className="py-3 px-4 font-mono">{u.id}</td>
                    <td className="py-3 px-4 font-medium">{u.username} {isSelf && <span className="text-[10px] font-mono text-neutral-400">(you)</span>}</td>
                    <td className="py-3 px-4 font-mono">{u.role}</td>
                    <td className="py-3 px-4"><StatusBadge status={u.enabled ? 'ACTIVE' : 'FAILED'} label={u.enabled ? 'ENABLED' : 'DISABLED'} /></td>
                    <td className="py-3 px-4 font-mono text-neutral-500">{formatIST(u.createdAt)}</td>
                    <td className="py-3 px-4 text-right">
                      <button
                        type="button"
                        disabled={isSelf || updateMutation.isPending}
                        onClick={() => updateMutation.mutate({ id: u.id, nextRole: u.role, enabled: !u.enabled })}
                        className="text-xs border border-divider px-2.5 py-1 rounded hover:bg-neutral-50 disabled:opacity-40"
                      >
                        {u.enabled ? 'Disable' : 'Enable'}
                      </button>
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
