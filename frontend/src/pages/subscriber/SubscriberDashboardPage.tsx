import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { ResponsiveContainer, AreaChart, Area, Tooltip } from 'recharts';
import { ArrowRight, CreditCard, Layers, MessageSquareWarning } from 'lucide-react';
import { complaintsApi, rechargesApi, subscribersApi, usageApi } from '../../api/endpoints';
import { formatDataMb, formatINR, formatIST } from '../../utils/format';
import { StatusBadge } from '../../components/common/StatusBadge';

export function SubscriberDashboardPage() {
  const { data: profile, isLoading: loadingProfile } = useQuery({
    queryKey: ['subscriber', 'me'],
    queryFn: subscribersApi.me,
  });

  const { data: recharges } = useQuery({
    queryKey: ['recharges', 'me'],
    queryFn: () => rechargesApi.myHistory({ page: 0, size: 1 }),
  });

  const { data: complaints } = useQuery({
    queryKey: ['complaints', 'me'],
    queryFn: () => complaintsApi.myList({ page: 0, size: 10 }),
  });

  const { data: usage } = useQuery({
    queryKey: ['usage', 'me'],
    queryFn: () => usageApi.me(),
  });

  const lastRecharge = recharges?.content?.[0];
  const openComplaintsCount =
    complaints?.content?.filter((c) => c.status === 'OPEN' || c.status === 'IN_PROGRESS').length ?? 0;

  const sparkData = [...(usage?.records ?? [])].reverse().map((r) => ({
    date: r.usageDate,
    mb: r.dataUsedMb,
  }));

  if (loadingProfile) {
    return (
      <div className="space-y-4">
        <div className="h-8 w-48 bg-neutral-200 rounded animate-pulse" />
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <div className="h-32 bg-white border border-divider rounded" />
          <div className="h-32 bg-white border border-divider rounded" />
          <div className="h-32 bg-white border border-divider rounded" />
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-8">
      <div className="border-b border-divider pb-5 flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-[#0A0A0A]">
            {profile?.fullName ?? 'Subscriber Overview'}
          </h1>
          <p className="text-xs font-mono text-neutral-500 mt-1">
            {profile?.accountNumber} &bull; CIRCLE: {profile?.circleCode} ({profile?.circleName})
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Link
            to="/recharge"
            className="inline-flex items-center space-x-1.5 bg-brand hover:bg-brand-hover text-white text-xs font-medium px-3.5 py-2 rounded transition-colors duration-150"
          >
            <CreditCard className="w-3.5 h-3.5" strokeWidth={1.5} />
            <span>Recharge now</span>
          </Link>
          <Link
            to="/plans"
            className="inline-flex items-center space-x-1.5 bg-white border border-divider hover:bg-neutral-50 text-xs font-medium px-3.5 py-2 rounded"
          >
            <Layers className="w-3.5 h-3.5 text-neutral-500" strokeWidth={1.5} />
            <span>Compare plans</span>
          </Link>
        </div>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div className="bg-white border border-divider rounded p-5 space-y-2">
          <div className="text-[11px] font-mono uppercase tracking-wider text-neutral-400">Active Plan</div>
          <div className="text-base font-semibold text-[#0A0A0A]">
            {profile?.activePlanName ?? 'No active plan'}
          </div>
          <div className="pt-1">
            <StatusBadge status={profile?.status ?? 'ACTIVE'} />
          </div>
        </div>

        <div className="bg-white border border-divider rounded p-5 space-y-2">
          <div className="text-[11px] font-mono uppercase tracking-wider text-neutral-400">Last Recharge</div>
          {lastRecharge ? (
            <>
              <div className="text-base font-mono font-semibold text-[#0A0A0A]">
                {formatINR(lastRecharge.amount)}
              </div>
              <div className="text-xs text-neutral-500">
                {lastRecharge.planName} &bull; {formatIST(lastRecharge.createdAt)}
              </div>
            </>
          ) : (
            <div className="text-xs text-neutral-500">No recharges recorded yet.</div>
          )}
        </div>

        <div className="bg-white border border-divider rounded p-5 space-y-2">
          <div className="text-[11px] font-mono uppercase tracking-wider text-neutral-400">Open Complaints</div>
          <div className="text-base font-mono font-semibold text-[#0A0A0A]">{openComplaintsCount}</div>
          <Link
            to="/complaints/new"
            className="inline-flex items-center space-x-1 text-xs text-brand hover:underline"
          >
            <MessageSquareWarning className="w-3.5 h-3.5" strokeWidth={1.5} />
            <span>Report a network issue</span>
          </Link>
        </div>
      </div>

      {/* 30-day Usage Sparkline */}
      <div className="bg-white border border-divider rounded p-6 space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-sm font-semibold text-[#0A0A0A]">30-Day Data Usage</h2>
            <p className="text-xs text-neutral-500">
              Total consumed: <span className="font-mono font-medium text-[#0A0A0A]">{formatDataMb(usage?.totalDataMb ?? 0)}</span>
            </p>
          </div>
          <Link to="/usage" className="inline-flex items-center space-x-1 text-xs text-brand hover:underline">
            <span>Full analytics</span>
            <ArrowRight className="w-3.5 h-3.5" strokeWidth={1.5} />
          </Link>
        </div>

        {sparkData.length > 0 ? (
          <div className="h-44 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={sparkData}>
                <Tooltip
                  formatter={(value: number) => [`${value} MB`, 'Usage']}
                  contentStyle={{ fontSize: '12px', borderColor: '#E5E5E5' }}
                />
                <Area type="monotone" dataKey="mb" stroke="#0052FF" fill="#F0F4FF" strokeWidth={1.5} />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        ) : (
          <div className="h-28 flex items-center justify-center border border-dashed border-divider rounded text-xs text-neutral-500">
            No usage telemetry recorded in the past 30 days.
          </div>
        )}
      </div>
    </div>
  );
}
