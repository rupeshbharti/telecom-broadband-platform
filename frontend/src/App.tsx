import { useState } from 'react';
import { 
  Network, 
  Radio, 
  ShieldCheck, 
  ArrowRight, 
  SlidersHorizontal, 
  Clock,
  HardDriveDownload,
  Building2
} from 'lucide-react';

interface BroadbandPlan {
  code: string;
  name: string;
  price: number;
  validityDays: number;
  dataQuotaGb: number;
  speedMbps: number;
  fupSpeedMbps: number;
  ottBenefits: string;
  circleOverride?: { circle: string; price: number };
}

const SEEDED_PLANS: BroadbandPlan[] = [
  {
    code: 'FIBRE-100M-30D',
    name: 'Noida Fibre Starter 100M',
    price: 499,
    validityDays: 30,
    dataQuotaGb: 3300,
    speedMbps: 100,
    fupSpeedMbps: 2,
    ottBenefits: 'Standard connectivity pack',
    circleOverride: { circle: 'UPE', price: 449 },
  },
  {
    code: 'FIBRE-200M-30D',
    name: 'Noida Fibre Ultra 200M',
    price: 799,
    validityDays: 30,
    dataQuotaGb: 3300,
    speedMbps: 200,
    fupSpeedMbps: 5,
    ottBenefits: 'Disney+ Hotstar, SonyLIV',
  },
  {
    code: 'FIBRE-500M-30D',
    name: 'Noida Fibre GigaPro 500M',
    price: 1199,
    validityDays: 30,
    dataQuotaGb: 4000,
    speedMbps: 500,
    fupSpeedMbps: 10,
    ottBenefits: 'Netflix Basic, Amazon Prime, Disney+ Hotstar',
  },
  {
    code: 'FIBRE-1G-30D',
    name: 'Noida Fibre Enterprise Giga 1G',
    price: 2499,
    validityDays: 30,
    dataQuotaGb: 6000,
    speedMbps: 1000,
    fupSpeedMbps: 25,
    ottBenefits: 'Netflix Premium, Amazon Prime, Disney+ Hotstar, Zee5',
  },
];

const CIRCLES = [
  { code: 'ALL', name: 'All Circles' },
  { code: 'DEL', name: 'Delhi NCR' },
  { code: 'UPE', name: 'UP East' },
  { code: 'UPW', name: 'UP West' },
  { code: 'HR', name: 'Haryana' },
];

export default function App() {
  const [selectedCircle, setSelectedCircle] = useState('ALL');
  const [selectedPlanCode, setSelectedPlanCode] = useState<string>('FIBRE-200M-30D');
  const [activeTab, setActiveTab] = useState<'subscriber' | 'noc' | 'admin'>('subscriber');

  return (
    <div className="min-h-screen bg-[#FAFAFA] text-[#0A0A0A] flex flex-col font-sans">
      {/* 1. Header & Technical System Status */}
      <header className="bg-white border-b border-divider sticky top-0 z-40">
        <div className="max-w-7xl mx-auto px-6 h-14 flex items-center justify-between">
          <div className="flex items-center space-x-6">
            <div className="flex items-center space-x-2.5">
              <Network className="w-5 h-5 text-[#0A0A0A]" strokeWidth={1.5} />
              <span className="font-semibold text-sm tracking-tight uppercase">Noida Fibre</span>
            </div>
            <div className="h-4 w-px bg-divider"></div>
            <nav className="flex space-x-1">
              <button 
                onClick={() => setActiveTab('subscriber')}
                className={`px-3 py-1.5 text-xs font-medium rounded transition-colors duration-150 ${
                  activeTab === 'subscriber' ? 'bg-neutral-100 text-[#0A0A0A]' : 'text-neutral-500 hover:text-neutral-900'
                }`}
              >
                Subscriber Portal
              </button>
              <button 
                onClick={() => setActiveTab('noc')}
                className={`px-3 py-1.5 text-xs font-medium rounded transition-colors duration-150 ${
                  activeTab === 'noc' ? 'bg-neutral-100 text-[#0A0A0A]' : 'text-neutral-500 hover:text-neutral-900'
                }`}
              >
                NOC Incident Queue
              </button>
              <button 
                onClick={() => setActiveTab('admin')}
                className={`px-3 py-1.5 text-xs font-medium rounded transition-colors duration-150 ${
                  activeTab === 'admin' ? 'bg-neutral-100 text-[#0A0A0A]' : 'text-neutral-500 hover:text-neutral-900'
                }`}
              >
                Admin Registry
              </button>
            </nav>
          </div>

          <div className="flex items-center space-x-4 text-xs font-mono text-neutral-500">
            <span className="flex items-center space-x-1.5">
              <span className="w-1.5 h-1.5 rounded-full bg-emerald-600"></span>
              <span>CIRCUITS: 4 ACTIVE</span>
            </span>
            <span className="text-neutral-300">/</span>
            <span>POSTGRESQL 17</span>
            <span className="text-neutral-300">/</span>
            <span>FLYWAY V3</span>
          </div>
        </div>
      </header>

      {/* 2. Hero & Live Circuit Telemetry (Asymmetric 2-Column Split) */}
      <section className="border-b border-divider bg-white">
        <div className="max-w-7xl mx-auto px-6 py-16">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-12 items-start">
            {/* Left 7 Columns: Editorial Description & Scope */}
            <div className="lg:col-span-7 space-y-6">
              <h1 className="text-3xl sm:text-4xl font-semibold text-[#0A0A0A] tracking-tight leading-tight">
                Prepaid fibre distribution & incident triage across Delhi NCR circles.
              </h1>
              
              <p className="text-base text-neutral-600 leading-relaxed max-w-2xl">
                Direct-to-consumer plan provisioning, 30-minute complaint deduplication window, 
                and automated circle routing with deterministic normalization. Built on Spring Boot 3, 
                PostgreSQL 17, and React 18.
              </p>

              {/* Technical Capability Strip */}
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 py-4 border-y border-divider font-mono text-xs">
                <div>
                  <div className="text-neutral-400 uppercase tracking-wider text-[10px]">Speed Envelope</div>
                  <div className="mt-1 font-medium text-[#0A0A0A]">100M – 1,000M</div>
                </div>
                <div>
                  <div className="text-neutral-400 uppercase tracking-wider text-[10px]">FUP Standard</div>
                  <div className="mt-1 font-medium text-[#0A0A0A]">3,300 GB Base</div>
                </div>
                <div>
                  <div className="text-neutral-400 uppercase tracking-wider text-[10px]">NOC Dedupe</div>
                  <div className="mt-1 font-medium text-[#0A0A0A]">30-Min Window</div>
                </div>
                <div>
                  <div className="text-neutral-400 uppercase tracking-wider text-[10px]">Transit Latency</div>
                  <div className="mt-1 font-medium text-[#0A0A0A]">&lt; 15 ms Target</div>
                </div>
              </div>

              {/* Action Buttons */}
              <div className="flex flex-wrap items-center gap-3 pt-2">
                <a 
                  href="#plans-matrix"
                  className="inline-flex items-center space-x-2 bg-brand hover:bg-brand-hover text-white text-xs font-medium px-4 py-2.5 rounded transition-colors duration-150"
                >
                  <span>Select Plan & Recharge</span>
                  <ArrowRight className="w-3.5 h-3.5" strokeWidth={1.5} />
                </a>
                <button 
                  onClick={() => setActiveTab('noc')}
                  className="inline-flex items-center space-x-2 bg-white hover:bg-neutral-50 text-[#0A0A0A] border border-divider text-xs font-medium px-4 py-2.5 rounded transition-colors duration-150"
                >
                  <Radio className="w-3.5 h-3.5 text-neutral-500" strokeWidth={1.5} />
                  <span>Inspect NOC Complaint Queue</span>
                </button>
              </div>
            </div>

            {/* Right 5 Columns: Live Subscriber Circuit Diagnostic Ledger */}
            <div className="lg:col-span-5 bg-[#FAFAFA] border border-divider rounded-md p-6 space-y-5">
              <div className="flex items-center justify-between border-b border-divider pb-3">
                <div className="text-xs font-medium text-[#0A0A0A]">Active Account Diagnostic</div>
                <div className="font-mono text-[11px] text-neutral-500">SUB-NOIDA-10001</div>
              </div>

              <div className="space-y-3 text-xs">
                <div className="flex justify-between items-center py-1">
                  <span className="text-neutral-500">Subscriber Name</span>
                  <span className="font-medium text-[#0A0A0A]">Rupesh Sharma</span>
                </div>
                <div className="flex justify-between items-center py-1">
                  <span className="text-neutral-500">Primary Circle</span>
                  <span className="font-mono font-medium text-[#0A0A0A]">UPE (UP East)</span>
                </div>
                <div className="flex justify-between items-center py-1">
                  <span className="text-neutral-500">Gateway Node</span>
                  <span className="font-mono text-neutral-700">NOIDA-SEC62-01</span>
                </div>
                <div className="flex justify-between items-center py-1">
                  <span className="text-neutral-500">Active Plan</span>
                  <span className="font-mono font-medium text-[#0A0A0A]">Fibre Ultra 200M</span>
                </div>
              </div>

              {/* Data Quota Usage Gauge */}
              <div className="pt-2 border-t border-divider space-y-2">
                <div className="flex justify-between text-xs font-mono">
                  <span className="text-neutral-500">Cycle Data Consumption</span>
                  <span className="text-[#0A0A0A] font-medium">1,840 / 3,300 GB</span>
                </div>
                <div className="w-full bg-neutral-200 h-1.5 rounded-full overflow-hidden">
                  <div className="bg-brand h-full rounded-full" style={{ width: '55.7%' }}></div>
                </div>
                <div className="flex justify-between text-[11px] text-neutral-400 font-mono">
                  <span>55.7% consumed</span>
                  <span>14 days remaining</span>
                </div>
              </div>

              <div className="p-3 bg-white border border-divider rounded text-xs space-y-1">
                <div className="flex items-center space-x-2 text-neutral-900 font-medium">
                  <ShieldCheck className="w-4 h-4 text-emerald-600" strokeWidth={1.5} />
                  <span>Idempotency Protection Active</span>
                </div>
                <p className="text-[11px] text-neutral-500">
                  Transactions enforce a 5-minute deduplication key to prevent duplicate billing.
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* 3. Live Plan Comparison Ledger (Full Width Technical Data Matrix) */}
      <section id="plans-matrix" className="max-w-7xl mx-auto px-6 py-16 w-full space-y-8">
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 border-b border-divider pb-6">
          <div className="space-y-1">
            <h2 className="text-xl font-semibold tracking-tight text-[#0A0A0A]">
              Prepaid Plan Directory
            </h2>
            <p className="text-xs text-neutral-500">
              Filter broadband tariffs by circle availability, fair usage quota, and included OTT entitlements.
            </p>
          </div>

          {/* Circle Selector Tabs */}
          <div className="flex items-center space-x-1 p-1 bg-white border border-divider rounded">
            <SlidersHorizontal className="w-3.5 h-3.5 text-neutral-400 ml-2 mr-1" strokeWidth={1.5} />
            {CIRCLES.map((c) => (
              <button
                key={c.code}
                onClick={() => setSelectedCircle(c.code)}
                className={`px-2.5 py-1 text-xs font-mono transition-colors duration-150 rounded ${
                  selectedCircle === c.code 
                    ? 'bg-neutral-900 text-white' 
                    : 'text-neutral-600 hover:text-neutral-900'
                }`}
              >
                {c.code}
              </button>
            ))}
          </div>
        </div>

        {/* Plan Table Matrix */}
        <div className="bg-white border border-divider rounded-md overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="border-b border-divider bg-neutral-50/70 font-mono text-[11px] text-neutral-500 uppercase tracking-wider">
                  <th className="py-3 px-4 font-medium">Plan Code</th>
                  <th className="py-3 px-4 font-medium">Speed</th>
                  <th className="py-3 px-4 font-medium">Data Quota</th>
                  <th className="py-3 px-4 font-medium">Post-FUP</th>
                  <th className="py-3 px-4 font-medium">Benefits</th>
                  <th className="py-3 px-4 font-medium text-right">Monthly Tariff</th>
                  <th className="py-3 px-4 font-medium text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-divider font-sans">
                {SEEDED_PLANS.map((plan) => {
                  const isSelected = selectedPlanCode === plan.code;
                  const hasOverride = selectedCircle === 'UPE' && plan.circleOverride?.circle === 'UPE';
                  const effectivePrice = hasOverride ? plan.circleOverride!.price : plan.price;

                  return (
                    <tr 
                      key={plan.code}
                      className={`hover:bg-neutral-50/80 transition-colors duration-150 ${
                        isSelected ? 'bg-neutral-50/50' : ''
                      }`}
                    >
                      <td className="py-4 px-4">
                        <div className="font-medium text-[#0A0A0A]">{plan.name}</div>
                        <div className="font-mono text-[11px] text-neutral-400 mt-0.5">{plan.code}</div>
                      </td>
                      <td className="py-4 px-4 font-mono font-medium text-[#0A0A0A]">
                        {plan.speedMbps} Mbps
                      </td>
                      <td className="py-4 px-4 font-mono text-neutral-600">
                        {plan.dataQuotaGb.toLocaleString()} GB
                      </td>
                      <td className="py-4 px-4 font-mono text-neutral-500">
                        {plan.fupSpeedMbps} Mbps
                      </td>
                      <td className="py-4 px-4 text-neutral-600 max-w-xs truncate">
                        {plan.ottBenefits}
                      </td>
                      <td className="py-4 px-4 font-mono text-right">
                        <span className="text-sm font-semibold text-[#0A0A0A]">₹{effectivePrice}</span>
                        <span className="text-neutral-400 text-[11px]">/{plan.validityDays}d</span>
                        {hasOverride && (
                          <div className="text-[10px] text-emerald-700 font-sans font-medium">
                            UPE circle discount applied
                          </div>
                        )}
                      </td>
                      <td className="py-4 px-4 text-right">
                        <button
                          onClick={() => setSelectedPlanCode(plan.code)}
                          className={`px-3 py-1.5 text-xs font-medium rounded transition-colors duration-150 ${
                            isSelected 
                              ? 'bg-neutral-900 text-white' 
                              : 'bg-white border border-divider text-neutral-800 hover:bg-neutral-100'
                          }`}
                        >
                          {isSelected ? 'Configured' : 'Select'}
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      </section>

      {/* 4. Asymmetric Ingestion & Resiliency Technical Breakdown */}
      <section className="border-t border-divider bg-white py-16">
        <div className="max-w-7xl mx-auto px-6 space-y-12">
          <div className="max-w-2xl space-y-2">
            <h2 className="text-xl font-semibold tracking-tight text-[#0A0A0A]">
              Deterministic Data Normalization Pipeline
            </h2>
            <p className="text-xs text-neutral-500 leading-relaxed">
              Real-world telecom logs contain missing circles, non-standard tower identifiers, 
              and duplicate complaints across call centres and apps. All ingestion rules run in isolated, 
              unit-tested normalizers.
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <div className="border border-divider p-5 rounded-md space-y-3 bg-[#FAFAFA]">
              <div className="flex items-center space-x-2 text-xs font-mono font-medium text-[#0A0A0A]">
                <Building2 className="w-4 h-4 text-neutral-700" strokeWidth={1.5} />
                <span>Circle Fallback Cascade</span>
              </div>
              <p className="text-xs text-neutral-600 leading-relaxed">
                If an ingestion record lacks a circle code, the pipeline coalesces from subscriber home circle, 
                then tower session, and finally assigns sentinel <code className="font-mono text-neutral-800 bg-neutral-200/60 px-1 py-0.5 rounded">UNK</code> with <code className="font-mono text-neutral-800">circle_inferred=true</code>.
              </p>
            </div>

            <div className="border border-divider p-5 rounded-md space-y-3 bg-[#FAFAFA]">
              <div className="flex items-center space-x-2 text-xs font-mono font-medium text-[#0A0A0A]">
                <HardDriveDownload className="w-4 h-4 text-neutral-700" strokeWidth={1.5} />
                <span>Unmatched Tower Aliasing</span>
              </div>
              <p className="text-xs text-neutral-600 leading-relaxed">
                Unknown tower codes are preserved in <code className="font-mono text-neutral-800 bg-neutral-200/60 px-1 py-0.5 rounded">rawTowerCode</code> and flagged for review. Admin mapping backfills all historical references without data loss.
              </p>
            </div>

            <div className="border border-divider p-5 rounded-md space-y-3 bg-[#FAFAFA]">
              <div className="flex items-center space-x-2 text-xs font-mono font-medium text-[#0A0A0A]">
                <Clock className="w-4 h-4 text-neutral-700" strokeWidth={1.5} />
                <span>30-Minute Dedupe Window</span>
              </div>
              <p className="text-xs text-neutral-600 leading-relaxed">
                Complaints matching subscriber, tower, and category within 30 minutes are merged under a single parent ticket, eliminating duplicate NOC dispatches.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* 5. Production Footer */}
      <footer className="border-t border-divider bg-white py-8 text-xs text-neutral-500">
        <div className="max-w-7xl mx-auto px-6 flex flex-col sm:flex-row justify-between items-center gap-4">
          <div className="flex items-center space-x-4">
            <span className="font-semibold text-[#0A0A0A]">NOIDA FIBRE</span>
            <span>&copy; {new Date().getFullYear()} Noida Fibre Broadband Provider</span>
          </div>
          <div className="flex items-center space-x-4 font-mono text-[11px] text-neutral-400">
            <span>API: /api/v1</span>
            <span>&bull;</span>
            <span>DOCS: /swagger-ui.html</span>
            <span>&bull;</span>
            <span>AUTH: JWT + RBAC</span>
          </div>
        </div>
      </footer>
    </div>
  );
}
