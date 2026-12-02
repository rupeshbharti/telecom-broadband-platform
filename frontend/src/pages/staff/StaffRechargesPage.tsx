import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Download } from 'lucide-react';
import { rechargesApi } from '../../api/endpoints';
import { StatusBadge } from '../../components/common/StatusBadge';
import { formatINR, formatIST } from '../../utils/format';

export function StaffRechargesPage() {
  const [status, setStatus] = useState('');
  const [circle, setCircle] = useState('');

  const { data, isLoading } = useQuery({
    queryKey: ['staff', 'recharges', status, circle],
    queryFn: () =>
      rechargesApi.list({
        status: status || undefined,
        circle: circle || undefined,
        size: 50,
      }),
  });

  const exportCsv = () => {
    const rows = data?.content ?? [];
    const header = ['ID', 'Account', 'Plan', 'Circle', 'CircleInferred', 'Amount', 'Status', 'PaymentRef', 'CreatedAt'];
    const lines = [
      header.join(','),
      ...rows.map((r) =>
        [
          r.id,
          r.subscriberAccount,
          `"${r.planName}"`,
          r.circleCode,
          r.circleInferred,
          r.amount,
          r.status,
          r.paymentRef,
          r.createdAt,
        ].join(',')
      ),
    ];
    const blob = new Blob([lines.join('\n')], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `recharges-export-${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6">
      <div className="border-b border-divider pb-4 flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Recharge Audit Log</h1>
          <p className="text-xs text-neutral-500 mt-1">
            Inspect transactions and review records with inferred or unknown circles.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <select
            aria-label="Filter by status"
            value={status}
            onChange={(e) => setStatus(e.target.value)}
            className="px-3 py-1.5 text-xs border border-divider rounded bg-white font-mono"
          >
            <option value="">ALL STATUS</option>
            <option value="SUCCESS">SUCCESS</option>
            <option value="FAILED">FAILED</option>
          </select>
          <input
            type="text"
            placeholder="Circle (e.g. UPE, UNK)"
            value={circle}
            onChange={(e) => setCircle(e.target.value)}
            className="px-3 py-1.5 text-xs border border-divider rounded bg-white font-mono w-40"
          />
          <button
            type="button"
            onClick={exportCsv}
            className="inline-flex items-center space-x-1.5 bg-white border border-divider hover:bg-neutral-50 text-xs font-medium px-3 py-1.5 rounded"
          >
            <Download className="w-3.5 h-3.5 text-neutral-600" strokeWidth={1.5} />
            <span>Export CSV</span>
          </button>
        </div>
      </div>

      <div className="bg-white border border-divider rounded overflow-x-auto">
        <table className="w-full text-left border-collapse text-xs">
          <thead>
            <tr className="border-b border-divider bg-neutral-50 font-mono text-[11px] text-neutral-500 uppercase">
              <th className="py-3 px-4">Ref</th>
              <th className="py-3 px-4">Subscriber</th>
              <th className="py-3 px-4">Plan</th>
              <th className="py-3 px-4">Circle</th>
              <th className="py-3 px-4 text-right">Amount</th>
              <th className="py-3 px-4">Status</th>
              <th className="py-3 px-4">Timestamp (IST)</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-divider">
            {isLoading ? (
              <tr>
                <td colSpan={7} className="p-6 font-mono text-neutral-400">LOADING RECHARGES...</td>
              </tr>
            ) : data?.content.length === 0 ? (
              <tr>
                <td colSpan={7} className="p-6 text-neutral-500">No recharge transactions found.</td>
              </tr>
            ) : (
              data?.content.map((r) => (
                <tr key={r.id} className="hover:bg-neutral-50">
                  <td className="py-3 px-4 font-mono text-[11px]">{r.paymentRef}</td>
                  <td className="py-3 px-4 font-mono">{r.subscriberAccount}</td>
                  <td className="py-3 px-4">{r.planName}</td>
                  <td className="py-3 px-4 font-mono">
                    <span className="mr-2">{r.circleCode}</span>
                    {(r.circleInferred || r.circleCode === 'UNK') && (
                      <StatusBadge status="NEEDS_REVIEW" label="NEEDS REVIEW" />
                    )}
                  </td>
                  <td className="py-3 px-4 font-mono text-right font-medium">{formatINR(r.amount)}</td>
                  <td className="py-3 px-4"><StatusBadge status={r.status} /></td>
                  <td className="py-3 px-4 font-mono text-neutral-500">{formatIST(r.createdAt)}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
