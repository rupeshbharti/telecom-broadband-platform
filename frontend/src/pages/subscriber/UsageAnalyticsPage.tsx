import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { ResponsiveContainer, AreaChart, Area, XAxis, YAxis, Tooltip, CartesianGrid } from 'recharts';
import { usageApi } from '../../api/endpoints';
import { formatDataMb } from '../../utils/format';

export function UsageAnalyticsPage() {
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [groupBy, setGroupBy] = useState<'daily' | 'monthly'>('daily');

  const { data, isLoading } = useQuery({
    queryKey: ['usage', 'me', startDate, endDate],
    queryFn: () =>
      usageApi.me({
        startDate: startDate || undefined,
        endDate: endDate || undefined,
      }),
  });

  const rawRecords = data?.records ?? [];
  const chartData =
    groupBy === 'daily'
      ? [...rawRecords].reverse().map((r) => ({ label: r.usageDate, mb: r.dataUsedMb, sessions: r.sessionCount }))
      : Object.values(
          rawRecords.reduce<Record<string, { label: string; mb: number; sessions: number }>>((acc, r) => {
            const month = r.usageDate.slice(0, 7);
            if (!acc[month]) acc[month] = { label: month, mb: 0, sessions: 0 };
            acc[month].mb += r.dataUsedMb;
            acc[month].sessions += r.sessionCount;
            return acc;
          }, {})
        );

  return (
    <div className="space-y-6">
      <div className="border-b border-divider pb-4 flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Usage Analytics</h1>
          <p className="text-xs text-neutral-500 mt-1">Daily and monthly broadband consumption logs.</p>
        </div>

        <div className="flex flex-wrap items-center gap-2 text-xs">
          <input
            type="date"
            aria-label="Start date"
            value={startDate}
            onChange={(e) => setStartDate(e.target.value)}
            className="border border-divider rounded px-2.5 py-1.5 bg-white font-mono"
          />
          <input
            type="date"
            aria-label="End date"
            value={endDate}
            onChange={(e) => setEndDate(e.target.value)}
            className="border border-divider rounded px-2.5 py-1.5 bg-white font-mono"
          />
          <div className="flex border border-divider rounded bg-white p-0.5">
            <button
              type="button"
              onClick={() => setGroupBy('daily')}
              className={`px-2.5 py-1 rounded text-xs font-mono ${groupBy === 'daily' ? 'bg-neutral-900 text-white' : 'text-neutral-600'}`}
            >
              Daily
            </button>
            <button
              type="button"
              onClick={() => setGroupBy('monthly')}
              className={`px-2.5 py-1 rounded text-xs font-mono ${groupBy === 'monthly' ? 'bg-neutral-900 text-white' : 'text-neutral-600'}`}
            >
              Monthly
            </button>
          </div>
        </div>
      </div>

      {/* Summary KPIs */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <div className="bg-white border border-divider rounded p-4">
          <div className="text-[10px] font-mono text-neutral-400">TOTAL CONSUMED</div>
          <div className="text-base font-mono font-semibold mt-1">{formatDataMb(data?.totalDataMb ?? 0)}</div>
        </div>
        <div className="bg-white border border-divider rounded p-4">
          <div className="text-[10px] font-mono text-neutral-400">DAILY AVERAGE</div>
          <div className="text-base font-mono font-semibold mt-1">{formatDataMb(data?.averageDailyMb ?? 0)}</div>
        </div>
        <div className="bg-white border border-divider rounded p-4">
          <div className="text-[10px] font-mono text-neutral-400">PEAK DAY</div>
          <div className="text-base font-mono font-semibold mt-1">
            {data?.peakDate ? `${data.peakDate} (${formatDataMb(data.peakDateMb)})` : '—'}
          </div>
        </div>
        <div className="bg-white border border-divider rounded p-4">
          <div className="text-[10px] font-mono text-neutral-400">TOTAL SESSIONS</div>
          <div className="text-base font-mono font-semibold mt-1">{data?.totalSessions ?? 0}</div>
        </div>
      </div>

      {/* Chart */}
      <div className="bg-white border border-divider rounded p-6">
        {isLoading ? (
          <div className="h-64 animate-pulse bg-neutral-100 rounded" />
        ) : chartData.length === 0 ? (
          <div className="h-48 flex items-center justify-center text-xs text-neutral-500">
            No usage records found for the selected date range.
          </div>
        ) : (
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={chartData}>
                <CartesianGrid stroke="#E5E5E5" strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="label" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip contentStyle={{ fontSize: '12px', borderColor: '#E5E5E5' }} />
                <Area type="monotone" dataKey="mb" name="Data (MB)" stroke="#0052FF" fill="#F0F4FF" strokeWidth={1.5} />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        )}
      </div>

      {/* Accessible Data Table */}
      <div className="bg-white border border-divider rounded overflow-x-auto">
        <table className="w-full text-left border-collapse text-xs">
          <thead>
            <tr className="border-b border-divider bg-neutral-50 font-mono text-[11px] text-neutral-500 uppercase">
              <th className="py-3 px-4">Date</th>
              <th className="py-3 px-4">Tower</th>
              <th className="py-3 px-4 text-right">Sessions</th>
              <th className="py-3 px-4 text-right">Data Used</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-divider">
            {rawRecords.map((r) => (
              <tr key={r.id}>
                <td className="py-3 px-4 font-mono">{r.usageDate}</td>
                <td className="py-3 px-4 font-mono text-neutral-600">{r.towerCode ?? r.rawTowerCode ?? '—'}</td>
                <td className="py-3 px-4 font-mono text-right">{r.sessionCount}</td>
                <td className="py-3 px-4 font-mono text-right font-medium">{formatDataMb(r.dataUsedMb)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
