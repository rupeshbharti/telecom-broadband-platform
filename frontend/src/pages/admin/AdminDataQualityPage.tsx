import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { adminApi, towersApi } from '../../api/endpoints';
import { extractApiError } from '../../api/client';
import { useToast } from '../../context/ToastContext';
import { formatIST } from '../../utils/format';

export function AdminDataQualityPage() {
  const { showToast } = useToast();
  const queryClient = useQueryClient();
  const [selectedTowerMap, setSelectedTowerMap] = useState<Record<string, string>>({});

  const { data: unmatched, isLoading: loadingUnmatched } = useQuery({
    queryKey: ['admin', 'unmatched-towers'],
    queryFn: towersApi.unmatched,
  });

  const { data: towersPage } = useQuery({
    queryKey: ['admin', 'towers'],
    queryFn: () => towersApi.list({ size: 50 }),
  });

  const { data: auditLogs } = useQuery({
    queryKey: ['admin', 'audit-logs'],
    queryFn: () => adminApi.auditLogs({ page: 0, size: 30 }),
  });

  const mapMutation = useMutation({
    mutationFn: ({ rawCode, towerId }: { rawCode: string; towerId: number }) =>
      towersApi.mapUnmatched(rawCode, towerId),
    onSuccess: (res) => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'unmatched-towers'] });
      queryClient.invalidateQueries({ queryKey: ['admin', 'audit-logs'] });
      showToast(`Backfilled ${res.usageRecordsUpdated + res.complaintsUpdated} records.`, 'success');
    },
    onError: (err) => {
      const p = extractApiError(err);
      showToast(p.message, 'error', p.requestId);
    },
  });

  return (
    <div className="space-y-8">
      <div className="border-b border-divider pb-4">
        <h1 className="text-2xl font-semibold tracking-tight">Data Quality & Audit Trail</h1>
        <p className="text-xs text-neutral-500 mt-1">
          Resolve unmatched tower codes via backfill mapping and inspect immutable system audit logs.
        </p>
      </div>

      {/* Unmatched Towers */}
      <div className="space-y-3">
        <h2 className="text-sm font-semibold">Unmatched Tower Codes</h2>
        <div className="bg-white border border-divider rounded overflow-x-auto">
          <table className="w-full text-left border-collapse text-xs">
            <thead>
              <tr className="border-b border-divider bg-neutral-50 font-mono text-[11px] text-neutral-500 uppercase">
                <th className="py-3 px-4">Raw Code</th>
                <th className="py-3 px-4 text-right">Usage Rows</th>
                <th className="py-3 px-4 text-right">Complaints</th>
                <th className="py-3 px-4">Map to Master Tower</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-divider">
              {loadingUnmatched ? (
                <tr><td colSpan={4} className="p-6 font-mono text-neutral-400">SCANNING UNMATCHED TOWERS...</td></tr>
              ) : unmatched?.length === 0 ? (
                <tr><td colSpan={4} className="p-6 text-neutral-500">All tower references are matched to the master registry.</td></tr>
              ) : (
                unmatched?.map((u) => (
                  <tr key={u.rawTowerCode}>
                    <td className="py-3 px-4 font-mono font-medium">{u.rawTowerCode}</td>
                    <td className="py-3 px-4 font-mono text-right">{u.usageRecordCount}</td>
                    <td className="py-3 px-4 font-mono text-right">{u.complaintCount}</td>
                    <td className="py-3 px-4">
                      <div className="flex items-center space-x-2">
                        <select
                          aria-label={`Select target tower for ${u.rawTowerCode}`}
                          value={selectedTowerMap[u.rawTowerCode] ?? ''}
                          onChange={(e) =>
                            setSelectedTowerMap((prev) => ({ ...prev, [u.rawTowerCode]: e.target.value }))
                          }
                          className="px-2.5 py-1 border border-divider rounded bg-white font-mono"
                        >
                          <option value="">Select master tower...</option>
                          {towersPage?.content.map((t) => (
                            <option key={t.id} value={t.id}>
                              {t.towerCode} ({t.circleCode})
                            </option>
                          ))}
                        </select>
                        <button
                          type="button"
                          disabled={!selectedTowerMap[u.rawTowerCode] || mapMutation.isPending}
                          onClick={() =>
                            mapMutation.mutate({
                              rawCode: u.rawTowerCode,
                              towerId: Number(selectedTowerMap[u.rawTowerCode]),
                            })
                          }
                          className="bg-brand hover:bg-brand-hover disabled:opacity-40 text-white px-3 py-1 rounded font-medium"
                        >
                          Map & Backfill
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Audit Logs */}
      <div className="space-y-3">
        <h2 className="text-sm font-semibold">System Audit Log</h2>
        <div className="bg-white border border-divider rounded overflow-x-auto">
          <table className="w-full text-left border-collapse text-xs">
            <thead>
              <tr className="border-b border-divider bg-neutral-50 font-mono text-[11px] text-neutral-500 uppercase">
                <th className="py-2.5 px-4">Timestamp (IST)</th>
                <th className="py-2.5 px-4">Actor</th>
                <th className="py-2.5 px-4">Entity</th>
                <th className="py-2.5 px-4">Action</th>
                <th className="py-2.5 px-4">Detail</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-divider">
              {auditLogs?.content.map((a) => (
                <tr key={a.id}>
                  <td className="py-2.5 px-4 font-mono text-neutral-500 whitespace-nowrap">{formatIST(a.createdAt)}</td>
                  <td className="py-2.5 px-4 font-mono">{a.actor}</td>
                  <td className="py-2.5 px-4 font-mono">{a.entityType}#{a.entityId ?? '—'}</td>
                  <td className="py-2.5 px-4 font-mono">{a.action}</td>
                  <td className="py-2.5 px-4 text-neutral-700">{a.detail}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
