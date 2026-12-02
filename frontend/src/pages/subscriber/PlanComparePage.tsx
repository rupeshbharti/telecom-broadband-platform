import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { ArrowLeft } from 'lucide-react';
import { plansApi } from '../../api/endpoints';
import { formatINR } from '../../utils/format';

export function PlanComparePage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const idsParam = searchParams.get('ids') ?? '';
  const circle = searchParams.get('circle') ?? 'ALL';
  const ids = idsParam
    .split(',')
    .map((s) => Number(s.trim()))
    .filter((n) => !Number.isNaN(n) && n > 0);

  const { data, isLoading, isError } = useQuery({
    queryKey: ['plans', 'compare', ids, circle],
    queryFn: () => plansApi.compare(ids, circle !== 'ALL' ? circle : undefined),
    enabled: ids.length >= 2 && ids.length <= 3,
  });

  if (ids.length < 2 || ids.length > 3) {
    return (
      <div className="bg-white border border-divider rounded p-8 space-y-3">
        <h1 className="text-lg font-semibold">Select 2 to 3 plans to compare</h1>
        <Link to="/plans" className="inline-block text-xs text-brand hover:underline">
          Back to plan catalog
        </Link>
      </div>
    );
  }

  if (isLoading) {
    return <div className="text-xs font-mono text-neutral-500">LOADING COMPARISON MATRIX...</div>;
  }

  if (isError || !data) {
    return (
      <div className="bg-white border border-divider rounded p-8 text-xs text-red-700">
        Unable to load plan comparison.
      </div>
    );
  }

  const plans = data.plans;
  const minPrice = Math.min(...plans.map((p) => p.effectivePrice));
  const maxSpeed = Math.max(...plans.map((p) => p.speedMbps));
  const minCostPerGb = Math.min(...plans.map((p) => p.costPerGb));
  const minCostPerDay = Math.min(...plans.map((p) => p.costPerDay));

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between border-b border-divider pb-4">
        <div>
          <Link to="/plans" className="inline-flex items-center space-x-1 text-xs text-neutral-500 hover:text-[#0A0A0A] mb-2">
            <ArrowLeft className="w-3.5 h-3.5" strokeWidth={1.5} />
            <span>Back to catalog</span>
          </Link>
          <h1 className="text-2xl font-semibold tracking-tight">Plan Comparison Matrix</h1>
          <p className="text-xs font-mono text-neutral-500 mt-0.5">CIRCLE: {data.circleCode}</p>
        </div>
      </div>

      <div className="bg-white border border-divider rounded overflow-x-auto">
        <table className="w-full text-left border-collapse text-xs">
          <thead>
            <tr className="border-b border-divider bg-neutral-50">
              <th className="p-4 font-mono text-[11px] text-neutral-500 uppercase w-44">Metric</th>
              {plans.map((p) => (
                <th key={p.id} className="p-4 border-l border-divider min-w-[200px]">
                  <div className="font-mono text-[10px] text-neutral-400">{p.code}</div>
                  <div className="text-sm font-semibold text-[#0A0A0A]">{p.name}</div>
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y divide-divider">
            <tr>
              <td className="p-4 font-medium text-neutral-600">Tariff</td>
              {plans.map((p) => (
                <td key={p.id} className={`p-4 border-l border-divider font-mono ${p.effectivePrice === minPrice ? 'bg-emerald-50/50 font-semibold text-emerald-900' : ''}`}>
                  {formatINR(p.effectivePrice)}
                </td>
              ))}
            </tr>
            <tr>
              <td className="p-4 font-medium text-neutral-600">Validity</td>
              {plans.map((p) => (
                <td key={p.id} className="p-4 border-l border-divider font-mono">{p.validityDays} days</td>
              ))}
            </tr>
            <tr>
              <td className="p-4 font-medium text-neutral-600">Speed</td>
              {plans.map((p) => (
                <td key={p.id} className={`p-4 border-l border-divider font-mono ${p.speedMbps === maxSpeed ? 'bg-emerald-50/50 font-semibold text-emerald-900' : ''}`}>
                  {p.speedMbps} Mbps
                </td>
              ))}
            </tr>
            <tr>
              <td className="p-4 font-medium text-neutral-600">Data Quota</td>
              {plans.map((p) => (
                <td key={p.id} className="p-4 border-l border-divider font-mono">{p.dataQuotaGb} GB</td>
              ))}
            </tr>
            <tr>
              <td className="p-4 font-medium text-neutral-600">Post-FUP Speed</td>
              {plans.map((p) => (
                <td key={p.id} className="p-4 border-l border-divider font-mono">{p.fupSpeedMbps} Mbps</td>
              ))}
            </tr>
            <tr>
              <td className="p-4 font-medium text-neutral-600">Cost per GB</td>
              {plans.map((p) => (
                <td key={p.id} className={`p-4 border-l border-divider font-mono ${p.costPerGb === minCostPerGb ? 'bg-emerald-50/50 font-semibold text-emerald-900' : ''}`}>
                  {formatINR(p.costPerGb)}/GB
                </td>
              ))}
            </tr>
            <tr>
              <td className="p-4 font-medium text-neutral-600">Cost per Day</td>
              {plans.map((p) => (
                <td key={p.id} className={`p-4 border-l border-divider font-mono ${p.costPerDay === minCostPerDay ? 'bg-emerald-50/50 font-semibold text-emerald-900' : ''}`}>
                  {formatINR(p.costPerDay)}/day
                </td>
              ))}
            </tr>
            <tr>
              <td className="p-4 font-medium text-neutral-600">OTT Benefits</td>
              {plans.map((p) => (
                <td key={p.id} className="p-4 border-l border-divider text-neutral-600">{p.ottBenefits || '—'}</td>
              ))}
            </tr>
            <tr>
              <td className="p-4" />
              {plans.map((p) => (
                <td key={p.id} className="p-4 border-l border-divider">
                  <button
                    type="button"
                    onClick={() => navigate(`/recharge?planId=${p.id}&circle=${data.circleCode}`)}
                    className="w-full bg-brand hover:bg-brand-hover text-white text-xs font-medium py-2 rounded transition-colors duration-150"
                  >
                    Recharge with this plan
                  </button>
                </td>
              ))}
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  );
}
