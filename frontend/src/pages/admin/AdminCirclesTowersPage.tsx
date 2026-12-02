import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { circlesApi, towersApi } from '../../api/endpoints';
import { extractApiError } from '../../api/client';
import { useToast } from '../../context/ToastContext';
import { StatusBadge } from '../../components/common/StatusBadge';

export function AdminCirclesTowersPage() {
  const { showToast } = useToast();
  const queryClient = useQueryClient();

  const [circleCode, setCircleCode] = useState('');
  const [circleName, setCircleName] = useState('');
  const [circleState, setCircleState] = useState('');

  const [towerCode, setTowerCode] = useState('');
  const [towerCircle, setTowerCircle] = useState('UPW');

  const { data: circles } = useQuery({
    queryKey: ['circles'],
    queryFn: circlesApi.list,
  });

  const { data: towersPage } = useQuery({
    queryKey: ['admin', 'towers'],
    queryFn: () => towersApi.list({ size: 50 }),
  });

  const createCircleMutation = useMutation({
    mutationFn: () => circlesApi.create({ code: circleCode, name: circleName, state: circleState }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['circles'] });
      setCircleCode('');
      setCircleName('');
      setCircleState('');
      showToast('Circle created.', 'success');
    },
    onError: (err) => {
      const p = extractApiError(err);
      showToast(p.message, 'error', p.requestId);
    },
  });

  const createTowerMutation = useMutation({
    mutationFn: () => towersApi.create({ towerCode, circleCode: towerCircle, status: 'ACTIVE' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'towers'] });
      setTowerCode('');
      showToast('Tower added to master registry.', 'success');
    },
    onError: (err) => {
      const p = extractApiError(err);
      showToast(p.message, 'error', p.requestId);
    },
  });

  return (
    <div className="space-y-8">
      <div className="border-b border-divider pb-4">
        <h1 className="text-2xl font-semibold tracking-tight">Circles & Tower Registry</h1>
        <p className="text-xs text-neutral-500 mt-1">Manage telecom service circles and master tower identifiers.</p>
      </div>

      {/* Circles Section */}
      <div className="space-y-4">
        <h2 className="text-sm font-semibold">Telecom Circles</h2>
        <div className="bg-white border border-divider rounded p-4 flex flex-wrap gap-2 text-xs">
          <input placeholder="Code (e.g. RJ)" value={circleCode} onChange={(e) => setCircleCode(e.target.value)} className="px-3 py-1.5 border border-divider rounded font-mono w-32" />
          <input placeholder="Circle Name" value={circleName} onChange={(e) => setCircleName(e.target.value)} className="px-3 py-1.5 border border-divider rounded" />
          <input placeholder="State" value={circleState} onChange={(e) => setCircleState(e.target.value)} className="px-3 py-1.5 border border-divider rounded" />
          <button
            type="button"
            disabled={!circleCode || !circleName || !circleState || createCircleMutation.isPending}
            onClick={() => createCircleMutation.mutate()}
            className="bg-brand hover:bg-brand-hover disabled:opacity-50 text-white font-medium px-3.5 py-1.5 rounded"
          >
            Add circle
          </button>
        </div>

        <div className="bg-white border border-divider rounded overflow-x-auto">
          <table className="w-full text-left border-collapse text-xs">
            <thead>
              <tr className="border-b border-divider bg-neutral-50 font-mono text-[11px] text-neutral-500 uppercase">
                <th className="py-2.5 px-4">Code</th>
                <th className="py-2.5 px-4">Name</th>
                <th className="py-2.5 px-4">State</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-divider">
              {circles?.map((c) => (
                <tr key={c.id}>
                  <td className="py-2.5 px-4 font-mono font-medium">{c.code}</td>
                  <td className="py-2.5 px-4">{c.name}</td>
                  <td className="py-2.5 px-4 text-neutral-600">{c.state}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Towers Section */}
      <div className="space-y-4">
        <h2 className="text-sm font-semibold">Master Towers</h2>
        <div className="bg-white border border-divider rounded p-4 flex flex-wrap gap-2 text-xs">
          <input placeholder="Tower Code (e.g. NOIDA-SEC16-01)" value={towerCode} onChange={(e) => setTowerCode(e.target.value)} className="px-3 py-1.5 border border-divider rounded font-mono w-60" />
          <select value={towerCircle} onChange={(e) => setTowerCircle(e.target.value)} className="px-3 py-1.5 border border-divider rounded bg-white font-mono">
            {circles?.filter((c) => c.code !== 'UNK').map((c) => (
              <option key={c.code} value={c.code}>{c.code}</option>
            ))}
          </select>
          <button
            type="button"
            disabled={!towerCode || createTowerMutation.isPending}
            onClick={() => createTowerMutation.mutate()}
            className="bg-brand hover:bg-brand-hover disabled:opacity-50 text-white font-medium px-3.5 py-1.5 rounded"
          >
            Add tower
          </button>
        </div>

        <div className="bg-white border border-divider rounded overflow-x-auto">
          <table className="w-full text-left border-collapse text-xs">
            <thead>
              <tr className="border-b border-divider bg-neutral-50 font-mono text-[11px] text-neutral-500 uppercase">
                <th className="py-2.5 px-4">Tower Code</th>
                <th className="py-2.5 px-4">Circle</th>
                <th className="py-2.5 px-4">Coordinates</th>
                <th className="py-2.5 px-4">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-divider">
              {towersPage?.content.map((t) => (
                <tr key={t.id}>
                  <td className="py-2.5 px-4 font-mono font-medium">{t.towerCode}</td>
                  <td className="py-2.5 px-4 font-mono">{t.circleCode}</td>
                  <td className="py-2.5 px-4 font-mono text-neutral-500">
                    {t.lat != null && t.lng != null ? `${t.lat}, ${t.lng}` : '—'}
                  </td>
                  <td className="py-2.5 px-4"><StatusBadge status={t.status} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
