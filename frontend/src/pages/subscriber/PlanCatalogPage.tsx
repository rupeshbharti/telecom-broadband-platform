import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Search, SlidersHorizontal, ArrowRight } from 'lucide-react';
import { circlesApi, plansApi, subscribersApi } from '../../api/endpoints';
import { formatINR } from '../../utils/format';

export function PlanCatalogPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const navigate = useNavigate();
  const [compareIds, setCompareIds] = useState<number[]>([]);

  const { data: profile } = useQuery({
    queryKey: ['subscriber', 'me'],
    queryFn: subscribersApi.me,
    retry: false,
  });

  const circle = searchParams.get('circle') ?? profile?.circleCode ?? 'ALL';
  const maxPrice = searchParams.get('maxPrice') ?? '';
  const validity = searchParams.get('validity') ?? '';
  const minDataGb = searchParams.get('minDataGb') ?? '';
  const q = searchParams.get('q') ?? '';
  const sort = searchParams.get('sort') ?? 'price,asc';
  const page = Number(searchParams.get('page') ?? '0');

  const { data: circles } = useQuery({
    queryKey: ['circles'],
    queryFn: circlesApi.list,
  });

  const { data: plansPage, isLoading } = useQuery({
    queryKey: ['plans', { circle, maxPrice, validity, minDataGb, q, sort, page }],
    queryFn: () =>
      plansApi.list({
        circle: circle !== 'ALL' ? circle : undefined,
        maxPrice: maxPrice ? Number(maxPrice) : undefined,
        validity: validity ? Number(validity) : undefined,
        minDataGb: minDataGb ? Number(minDataGb) : undefined,
        q: q || undefined,
        sort,
        page,
        size: 12,
      }),
  });

  const updateFilter = (key: string, value: string) => {
    const next = new URLSearchParams(searchParams);
    if (value) next.set(key, value);
    else next.delete(key);
    next.set('page', '0');
    setSearchParams(next);
  };

  const clearFilters = () => setSearchParams({});

  const toggleCompare = (id: number) => {
    setCompareIds((prev) => {
      if (prev.includes(id)) return prev.filter((x) => x !== id);
      if (prev.length >= 3) return prev;
      return [...prev, id];
    });
  };

  return (
    <div className="space-y-6 pb-20">
      <div className="border-b border-divider pb-5 flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-[#0A0A0A]">Prepaid Plan Catalog</h1>
          <p className="text-xs text-neutral-500 mt-1">
            Filter fibre broadband tariffs by telecom circle, price cap, validity, and data quota.
          </p>
        </div>

        <div className="flex items-center space-x-2">
          <label htmlFor="sort-select" className="text-xs text-neutral-500">Sort:</label>
          <select
            id="sort-select"
            value={sort}
            onChange={(e) => updateFilter('sort', e.target.value)}
            className="text-xs border border-divider rounded px-2.5 py-1.5 bg-white font-mono"
          >
            <option value="price,asc">Price: Low to High</option>
            <option value="price,desc">Price: High to Low</option>
            <option value="speedMbps,desc">Speed: Fastest</option>
            <option value="dataQuotaGb,desc">Data Quota: Highest</option>
            <option value="validityDays,desc">Validity: Longest</option>
          </select>
        </div>
      </div>

      {/* Filters Bar */}
      <div className="bg-white border border-divider rounded p-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
        <div className="relative">
          <Search className="w-3.5 h-3.5 text-neutral-400 absolute left-3 top-2.5" strokeWidth={1.5} />
          <input
            type="text"
            placeholder="Search plan or OTT..."
            value={q}
            onChange={(e) => updateFilter('q', e.target.value)}
            className="w-full pl-8 pr-3 py-1.5 text-xs border border-divider rounded"
          />
        </div>

        <select
          aria-label="Filter by circle"
          value={circle}
          onChange={(e) => updateFilter('circle', e.target.value)}
          className="px-3 py-1.5 text-xs border border-divider rounded bg-white font-mono"
        >
          <option value="ALL">ALL CIRCLES</option>
          {circles
            ?.filter((c) => c.code !== 'UNK')
            .map((c) => (
              <option key={c.code} value={c.code}>
                {c.code} — {c.name}
              </option>
            ))}
        </select>

        <input
          type="number"
          placeholder="Max price (INR)"
          value={maxPrice}
          onChange={(e) => updateFilter('maxPrice', e.target.value)}
          className="px-3 py-1.5 text-xs border border-divider rounded font-mono"
        />

        <select
          aria-label="Filter by validity"
          value={validity}
          onChange={(e) => updateFilter('validity', e.target.value)}
          className="px-3 py-1.5 text-xs border border-divider rounded bg-white"
        >
          <option value="">Any validity</option>
          <option value="30">30 days</option>
          <option value="90">90 days</option>
        </select>

        <button
          type="button"
          onClick={clearFilters}
          className="inline-flex items-center justify-center space-x-1.5 px-3 py-1.5 text-xs border border-divider rounded hover:bg-neutral-50"
        >
          <SlidersHorizontal className="w-3.5 h-3.5 text-neutral-500" strokeWidth={1.5} />
          <span>Clear filters</span>
        </button>
      </div>

      {/* Plan Grid */}
      {isLoading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {[1, 2, 3].map((n) => (
            <div key={n} className="h-52 bg-white border border-divider rounded p-5 animate-pulse" />
          ))}
        </div>
      ) : plansPage?.content.length === 0 ? (
        <div className="bg-white border border-divider rounded p-12 text-center space-y-3">
          <p className="text-sm font-medium text-[#0A0A0A]">No matching plans for these filters</p>
          <p className="text-xs text-neutral-500">Try widening your price cap or clearing circle filters.</p>
          <button
            type="button"
            onClick={clearFilters}
            className="bg-neutral-900 text-white text-xs font-medium px-4 py-2 rounded"
          >
            Clear filters
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {plansPage?.content.map((plan) => {
            const checked = compareIds.includes(plan.id);
            return (
              <div
                key={plan.id}
                className="bg-white border border-divider rounded p-5 flex flex-col justify-between space-y-4"
              >
                <div className="space-y-3">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <div className="font-mono text-[10px] text-neutral-400">{plan.code}</div>
                      <h3 className="text-sm font-semibold text-[#0A0A0A]">{plan.name}</h3>
                    </div>
                    <div className="text-right font-mono">
                      <div className="text-base font-semibold text-[#0A0A0A]">{formatINR(plan.effectivePrice)}</div>
                      <div className="text-[10px] text-neutral-400">/{plan.validityDays}d</div>
                    </div>
                  </div>

                  <div className="grid grid-cols-3 gap-2 py-2.5 border-y border-divider font-mono text-xs">
                    <div>
                      <div className="text-[10px] text-neutral-400">SPEED</div>
                      <div className="font-medium">{plan.speedMbps}M</div>
                    </div>
                    <div>
                      <div className="text-[10px] text-neutral-400">QUOTA</div>
                      <div className="font-medium">{plan.dataQuotaGb} GB</div>
                    </div>
                    <div>
                      <div className="text-[10px] text-neutral-400">POST-FUP</div>
                      <div className="font-medium">{plan.fupSpeedMbps}M</div>
                    </div>
                  </div>

                  <p className="text-xs text-neutral-600">{plan.ottBenefits || 'Standard data connectivity'}</p>
                </div>

                <div className="flex items-center justify-between pt-2">
                  <label className="inline-flex items-center space-x-2 text-xs text-neutral-600 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={checked}
                      disabled={!checked && compareIds.length >= 3}
                      onChange={() => toggleCompare(plan.id)}
                      className="rounded border-divider text-brand focus:ring-brand"
                    />
                    <span>Compare</span>
                  </label>

                  <button
                    type="button"
                    onClick={() => navigate(`/recharge?planId=${plan.id}&circle=${circle}`)}
                    className="bg-brand hover:bg-brand-hover text-white text-xs font-medium px-3 py-1.5 rounded transition-colors duration-150"
                  >
                    Recharge
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Sticky Compare Tray */}
      {compareIds.length > 0 && (
        <div className="fixed bottom-4 left-1/2 -translate-x-1/2 z-40 bg-neutral-900 text-white px-5 py-3 rounded shadow-lg flex items-center space-x-4 text-xs">
          <span className="font-mono">{compareIds.length}/3 plans selected</span>
          <button
            type="button"
            onClick={() => setCompareIds([])}
            className="text-neutral-300 hover:text-white"
          >
            Clear
          </button>
          <button
            type="button"
            disabled={compareIds.length < 2}
            onClick={() => navigate(`/plans/compare?ids=${compareIds.join(',')}&circle=${circle}`)}
            className="inline-flex items-center space-x-1.5 bg-brand hover:bg-brand-hover disabled:opacity-40 text-white px-3 py-1.5 rounded font-medium"
          >
            <span>Compare now</span>
            <ArrowRight className="w-3.5 h-3.5" strokeWidth={1.5} />
          </button>
        </div>
      )}
    </div>
  );
}
