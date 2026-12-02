import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Plus, Trash2 } from 'lucide-react';
import { plansApi } from '../../api/endpoints';
import { extractApiError } from '../../api/client';
import { useToast } from '../../context/ToastContext';
import { StatusBadge } from '../../components/common/StatusBadge';
import { formatINR } from '../../utils/format';

export function AdminPlansPage() {
  const { showToast } = useToast();
  const queryClient = useQueryClient();
  const [showCreate, setShowCreate] = useState(false);

  const [code, setCode] = useState('');
  const [name, setName] = useState('');
  const [price, setPrice] = useState('599');
  const [validityDays, setValidityDays] = useState('30');
  const [dataQuotaGb, setDataQuotaGb] = useState('3300');
  const [speedMbps, setSpeedMbps] = useState('150');
  const [fupSpeedMbps, setFupSpeedMbps] = useState('4');
  const [ottBenefits, setOttBenefits] = useState('');

  const { data: plansPage, isLoading } = useQuery({
    queryKey: ['admin', 'plans'],
    queryFn: () => plansApi.list({ activeOnly: false, size: 50 }),
  });

  const createMutation = useMutation({
    mutationFn: () =>
      plansApi.create({
        code,
        name,
        price: Number(price),
        validityDays: Number(validityDays),
        dataQuotaGb: Number(dataQuotaGb),
        speedMbps: Number(speedMbps),
        fupSpeedMbps: Number(fupSpeedMbps),
        ottBenefits: ottBenefits || null,
        active: true,
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'plans'] });
      setShowCreate(false);
      setCode('');
      setName('');
      showToast('Plan created.', 'success');
    },
    onError: (err) => {
      const parsed = extractApiError(err);
      showToast(parsed.message, 'error', parsed.requestId);
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (id: number) => plansApi.remove(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'plans'] });
      showToast('Plan removed or deactivated.', 'info');
    },
    onError: (err) => {
      const parsed = extractApiError(err);
      showToast(parsed.message, 'error', parsed.requestId);
    },
  });

  return (
    <div className="space-y-6">
      <div className="border-b border-divider pb-4 flex items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Plan Master Catalog</h1>
          <p className="text-xs text-neutral-500 mt-1">Create, deactivate, or delete broadband tariff plans.</p>
        </div>
        <button
          type="button"
          onClick={() => setShowCreate(!showCreate)}
          className="inline-flex items-center space-x-1.5 bg-brand hover:bg-brand-hover text-white text-xs font-medium px-3.5 py-2 rounded"
        >
          <Plus className="w-3.5 h-3.5" strokeWidth={1.5} />
          <span>{showCreate ? 'Cancel' : 'New plan'}</span>
        </button>
      </div>

      {showCreate && (
        <div className="bg-white border border-divider rounded p-6 space-y-4 max-w-2xl">
          <h2 className="text-sm font-semibold">Create Broadband Plan</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
            <input placeholder="Code (e.g. FIBRE-150M-30D)" value={code} onChange={(e) => setCode(e.target.value)} className="px-3 py-2 border border-divider rounded font-mono" />
            <input placeholder="Plan Name" value={name} onChange={(e) => setName(e.target.value)} className="px-3 py-2 border border-divider rounded" />
            <input type="number" placeholder="Price (INR)" value={price} onChange={(e) => setPrice(e.target.value)} className="px-3 py-2 border border-divider rounded font-mono" />
            <input type="number" placeholder="Validity (days)" value={validityDays} onChange={(e) => setValidityDays(e.target.value)} className="px-3 py-2 border border-divider rounded font-mono" />
            <input type="number" placeholder="Quota (GB)" value={dataQuotaGb} onChange={(e) => setDataQuotaGb(e.target.value)} className="px-3 py-2 border border-divider rounded font-mono" />
            <input type="number" placeholder="Speed (Mbps)" value={speedMbps} onChange={(e) => setSpeedMbps(e.target.value)} className="px-3 py-2 border border-divider rounded font-mono" />
            <input type="number" placeholder="Post-FUP Speed (Mbps)" value={fupSpeedMbps} onChange={(e) => setFupSpeedMbps(e.target.value)} className="px-3 py-2 border border-divider rounded font-mono" />
            <input placeholder="OTT Benefits (optional)" value={ottBenefits} onChange={(e) => setOttBenefits(e.target.value)} className="px-3 py-2 border border-divider rounded" />
          </div>
          <button
            type="button"
            disabled={!code || !name || createMutation.isPending}
            onClick={() => createMutation.mutate()}
            className="bg-brand hover:bg-brand-hover disabled:opacity-50 text-white text-xs font-medium px-4 py-2 rounded"
          >
            Save plan
          </button>
        </div>
      )}

      <div className="bg-white border border-divider rounded overflow-x-auto">
        <table className="w-full text-left border-collapse text-xs">
          <thead>
            <tr className="border-b border-divider bg-neutral-50 font-mono text-[11px] text-neutral-500 uppercase">
              <th className="py-3 px-4">Code</th>
              <th className="py-3 px-4">Name</th>
              <th className="py-3 px-4">Speed</th>
              <th className="py-3 px-4">Quota</th>
              <th className="py-3 px-4 text-right">Price</th>
              <th className="py-3 px-4">Status</th>
              <th className="py-3 px-4 text-right">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-divider">
            {isLoading ? (
              <tr>
                <td colSpan={7} className="p-6 font-mono text-neutral-400">LOADING PLANS...</td>
              </tr>
            ) : (
              plansPage?.content.map((p) => (
                <tr key={p.id} className="hover:bg-neutral-50">
                  <td className="py-3 px-4 font-mono">{p.code}</td>
                  <td className="py-3 px-4 font-medium">{p.name}</td>
                  <td className="py-3 px-4 font-mono">{p.speedMbps} Mbps</td>
                  <td className="py-3 px-4 font-mono">{p.dataQuotaGb} GB</td>
                  <td className="py-3 px-4 font-mono text-right">{formatINR(p.price)}</td>
                  <td className="py-3 px-4">
                    <StatusBadge status={p.active ? 'ACTIVE' : 'CLOSED'} label={p.active ? 'ACTIVE' : 'INACTIVE'} />
                  </td>
                  <td className="py-3 px-4 text-right">
                    <button
                      type="button"
                      onClick={() => deleteMutation.mutate(p.id)}
                      aria-label={`Delete or deactivate ${p.code}`}
                      className="text-neutral-400 hover:text-red-700 p-1"
                    >
                      <Trash2 className="w-3.5 h-3.5" strokeWidth={1.5} />
                    </button>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
