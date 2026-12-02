import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Users, Radio, Receipt } from 'lucide-react';
import { adminApi } from '../../api/endpoints';

export function StaffDashboardPage() {
  const { data: stats, isLoading } = useQuery({
    queryKey: ['admin', 'stats'],
    queryFn: adminApi.stats,
  });

  return (
    <div className="space-y-8">
      <div className="border-b border-divider pb-4">
        <h1 className="text-2xl font-semibold tracking-tight">NOC Operations Overview</h1>
        <p className="text-xs text-neutral-500 mt-1">
          Subscriber lookup, complaint deduplication queue, and recharge audit logs.
        </p>
      </div>

      <div className="grid grid-cols-2 lg:grid-cols-5 gap-4">
        <div className="bg-white border border-divider rounded p-4">
          <div className="text-[10px] font-mono text-neutral-400">SUBSCRIBERS</div>
          <div className="text-xl font-mono font-semibold mt-1">{isLoading ? '—' : stats?.totalSubscribers}</div>
        </div>
        <div className="bg-white border border-divider rounded p-4">
          <div className="text-[10px] font-mono text-neutral-400">ACTIVE PLANS</div>
          <div className="text-xl font-mono font-semibold mt-1">{isLoading ? '—' : stats?.activePlans}</div>
        </div>
        <div className="bg-white border border-divider rounded p-4">
          <div className="text-[10px] font-mono text-neutral-400">RECHARGES</div>
          <div className="text-xl font-mono font-semibold mt-1">{isLoading ? '—' : stats?.totalRecharges}</div>
        </div>
        <div className="bg-white border border-divider rounded p-4">
          <div className="text-[10px] font-mono text-neutral-400">OPEN TICKETS</div>
          <div className="text-xl font-mono font-semibold mt-1 text-amber-700">
            {isLoading ? '—' : stats?.openComplaints}
          </div>
        </div>
        <div className="bg-white border border-divider rounded p-4">
          <div className="text-[10px] font-mono text-neutral-400">DEDUPLICATED</div>
          <div className="text-xl font-mono font-semibold mt-1">{isLoading ? '—' : stats?.duplicateComplaints}</div>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <Link to="/staff/subscribers" className="bg-white border border-divider rounded p-5 hover:bg-neutral-50 space-y-2">
          <Users className="w-4 h-4 text-neutral-700" strokeWidth={1.5} />
          <div className="text-sm font-semibold">Subscriber Search</div>
          <p className="text-xs text-neutral-500">Look up accounts by mobile, name, or account number.</p>
        </Link>
        <Link to="/staff/complaints" className="bg-white border border-divider rounded p-5 hover:bg-neutral-50 space-y-2">
          <Radio className="w-4 h-4 text-neutral-700" strokeWidth={1.5} />
          <div className="text-sm font-semibold">Complaint Triage Queue</div>
          <p className="text-xs text-neutral-500">Resolve open faults and merge duplicate reports.</p>
        </Link>
        <Link to="/staff/recharges" className="bg-white border border-divider rounded p-5 hover:bg-neutral-50 space-y-2">
          <Receipt className="w-4 h-4 text-neutral-700" strokeWidth={1.5} />
          <div className="text-sm font-semibold">Recharge Audit Log</div>
          <p className="text-xs text-neutral-500">Review inferred circles and export filtered CSV logs.</p>
        </Link>
      </div>
    </div>
  );
}
