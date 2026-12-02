import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Search, ArrowLeft } from 'lucide-react';
import { rechargesApi, subscribersApi, usageApi } from '../../api/endpoints';
import { StatusBadge } from '../../components/common/StatusBadge';
import { formatDataMb, formatINR, formatIST } from '../../utils/format';

export function StaffSubscribersPage() {
  const [q, setQ] = useState('');
  const [page, setPage] = useState(0);

  const { data, isLoading } = useQuery({
    queryKey: ['staff', 'subscribers', q, page],
    queryFn: () => subscribersApi.search({ q: q || undefined, page, size: 20 }),
  });

  return (
    <div className="space-y-6">
      <div className="border-b border-divider pb-4 flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Subscriber Directory</h1>
          <p className="text-xs text-neutral-500 mt-1">Search by full name, 10-digit mobile, or account number.</p>
        </div>
        <div className="relative w-full sm:w-72">
          <Search className="w-3.5 h-3.5 text-neutral-400 absolute left-3 top-2.5" strokeWidth={1.5} />
          <input
            type="text"
            placeholder="Name, mobile, or SUB-..."
            value={q}
            onChange={(e) => {
              setQ(e.target.value);
              setPage(0);
            }}
            className="w-full pl-8 pr-3 py-1.5 text-xs border border-divider rounded bg-white"
          />
        </div>
      </div>

      <div className="bg-white border border-divider rounded overflow-x-auto">
        <table className="w-full text-left border-collapse text-xs">
          <thead>
            <tr className="border-b border-divider bg-neutral-50 font-mono text-[11px] text-neutral-500 uppercase">
              <th className="py-3 px-4">Account</th>
              <th className="py-3 px-4">Name</th>
              <th className="py-3 px-4">Mobile</th>
              <th className="py-3 px-4">Circle</th>
              <th className="py-3 px-4">Active Plan</th>
              <th className="py-3 px-4">Status</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-divider">
            {isLoading ? (
              <tr>
                <td colSpan={6} className="p-6 font-mono text-neutral-400">SEARCHING SUBSCRIBERS...</td>
              </tr>
            ) : data?.content.length === 0 ? (
              <tr>
                <td colSpan={6} className="p-6 text-neutral-500">No subscribers match "{q}".</td>
              </tr>
            ) : (
              data?.content.map((s) => (
                <tr key={s.id} className="hover:bg-neutral-50">
                  <td className="py-3 px-4 font-mono">
                    <Link to={`/staff/subscribers/${s.id}`} className="text-brand hover:underline font-medium">
                      {s.accountNumber}
                    </Link>
                  </td>
                  <td className="py-3 px-4 font-medium">{s.fullName}</td>
                  <td className="py-3 px-4 font-mono text-neutral-600">{s.mobile}</td>
                  <td className="py-3 px-4 font-mono">{s.circleCode}</td>
                  <td className="py-3 px-4 text-neutral-600">{s.activePlanName ?? '—'}</td>
                  <td className="py-3 px-4"><StatusBadge status={s.status} /></td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function StaffSubscriberDetailPage() {
  const { id } = useParams();
  const subId = Number(id);

  const { data: sub, isLoading } = useQuery({
    queryKey: ['staff', 'subscriber', subId],
    queryFn: () => subscribersApi.get(subId),
  });

  const { data: planHistory } = useQuery({
    queryKey: ['staff', 'subscriber', subId, 'plan-history'],
    queryFn: () => subscribersApi.planHistory(subId),
  });

  const { data: recharges } = useQuery({
    queryKey: ['staff', 'subscriber', subId, 'recharges'],
    queryFn: () => rechargesApi.list({ subscriberId: subId, size: 10 }),
  });

  const { data: usage } = useQuery({
    queryKey: ['staff', 'subscriber', subId, 'usage'],
    queryFn: () => usageApi.bySubscriber(subId),
  });

  if (isLoading) return <div className="text-xs font-mono text-neutral-500">LOADING SUBSCRIBER...</div>;
  if (!sub) return <div className="text-xs text-red-700">Subscriber not found.</div>;

  return (
    <div className="space-y-6">
      <div>
        <Link to="/staff/subscribers" className="inline-flex items-center space-x-1 text-xs text-neutral-500 hover:text-[#0A0A0A] mb-2">
          <ArrowLeft className="w-3.5 h-3.5" strokeWidth={1.5} />
          <span>Back to directory</span>
        </Link>
        <h1 className="text-2xl font-semibold tracking-tight">{sub.fullName}</h1>
        <p className="text-xs font-mono text-neutral-500 mt-1">
          {sub.accountNumber} &bull; {sub.mobile} &bull; CIRCLE: {sub.circleCode}
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div className="bg-white border border-divider rounded p-4">
          <div className="text-[10px] font-mono text-neutral-400">ACTIVE PLAN</div>
          <div className="text-sm font-semibold mt-1">{sub.activePlanName ?? 'None'}</div>
        </div>
        <div className="bg-white border border-divider rounded p-4">
          <div className="text-[10px] font-mono text-neutral-400">30D DATA USAGE</div>
          <div className="text-sm font-mono font-semibold mt-1">{formatDataMb(usage?.totalDataMb ?? 0)}</div>
        </div>
        <div className="bg-white border border-divider rounded p-4">
          <div className="text-[10px] font-mono text-neutral-400">STATUS</div>
          <div className="mt-1"><StatusBadge status={sub.status} /></div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bg-white border border-divider rounded p-5 space-y-3">
          <h2 className="text-sm font-semibold">Recent Recharges</h2>
          {recharges?.content.length === 0 ? (
            <p className="text-xs text-neutral-500">No recharges recorded.</p>
          ) : (
            <div className="divide-y divide-divider text-xs">
              {recharges?.content.map((r) => (
                <div key={r.id} className="py-2.5 flex justify-between items-center">
                  <div>
                    <div className="font-medium">{r.planName}</div>
                    <div className="font-mono text-[10px] text-neutral-400">{r.paymentRef}</div>
                  </div>
                  <div className="text-right font-mono">
                    <div>{formatINR(r.amount)}</div>
                    <div className="text-[10px] text-neutral-400">{formatIST(r.createdAt)}</div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="bg-white border border-divider rounded p-5 space-y-3">
          <h2 className="text-sm font-semibold">Plan Change History</h2>
          {planHistory?.content.length === 0 ? (
            <p className="text-xs text-neutral-500">No plan transitions recorded.</p>
          ) : (
            <div className="divide-y divide-divider text-xs">
              {planHistory?.content.map((pc) => (
                <div key={pc.id} className="py-2.5 flex justify-between items-center">
                  <div>
                    <span className="text-neutral-500">{pc.fromPlanName ?? 'None'}</span> &rarr;{' '}
                    <span className="font-medium">{pc.toPlanName}</span>
                  </div>
                  <div className="font-mono text-[10px] text-neutral-400">{formatIST(pc.changedAt)}</div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
