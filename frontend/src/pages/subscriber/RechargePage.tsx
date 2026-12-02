import { useState } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2, AlertTriangle, ShieldCheck } from 'lucide-react';
import { plansApi, rechargesApi, subscribersApi } from '../../api/endpoints';
import { extractApiError } from '../../api/client';
import { useToast } from '../../context/ToastContext';
import { RechargeDto } from '../../types/api';
import { formatINR, formatIST } from '../../utils/format';

export function RechargePage() {
  const [searchParams] = useSearchParams();
  const { showToast } = useToast();
  const queryClient = useQueryClient();

  const initialPlanId = Number(searchParams.get('planId') ?? '0');
  const [step, setStep] = useState<1 | 2 | 3>(initialPlanId > 0 ? 2 : 1);
  const [selectedPlanId, setSelectedPlanId] = useState<number>(initialPlanId);
  const [simulateFailure, setSimulateFailure] = useState(false);
  const [idempotencyKey, setIdempotencyKey] = useState(() => crypto.randomUUID());
  const [receipt, setReceipt] = useState<RechargeDto | null>(null);

  const { data: profile } = useQuery({
    queryKey: ['subscriber', 'me'],
    queryFn: subscribersApi.me,
  });

  const { data: plansPage } = useQuery({
    queryKey: ['plans', 'all-active'],
    queryFn: () => plansApi.list({ activeOnly: true, size: 50 }),
  });

  const selectedPlan = plansPage?.content.find((p) => p.id === selectedPlanId);

  const mutation = useMutation({
    mutationFn: () => {
      if (!profile || !selectedPlanId) throw new Error('Missing subscriber or plan');
      return rechargesApi.initiate(
        {
          subscriberId: profile.id,
          planId: selectedPlanId,
          circleCode: profile.circleCode,
          simulateFailure,
        },
        idempotencyKey
      );
    },
    onSuccess: (res) => {
      setReceipt(res);
      setStep(3);
      queryClient.invalidateQueries({ queryKey: ['subscriber', 'me'] });
      queryClient.invalidateQueries({ queryKey: ['recharges', 'me'] });
    },
    onError: (err) => {
      const parsed = extractApiError(err);
      showToast(parsed.message, 'error', parsed.requestId);
    },
  });

  const startNewAttempt = () => {
    setIdempotencyKey(crypto.randomUUID());
    setReceipt(null);
    setStep(2);
  };

  return (
    <div className="max-w-2xl space-y-6">
      <div className="border-b border-divider pb-4">
        <h1 className="text-2xl font-semibold tracking-tight">Prepaid Recharge</h1>
        <div className="flex items-center space-x-3 mt-2 font-mono text-[11px] text-neutral-500">
          <span className={step === 1 ? 'text-[#0A0A0A] font-semibold' : ''}>1. SELECT PLAN</span>
          <span>/</span>
          <span className={step === 2 ? 'text-[#0A0A0A] font-semibold' : ''}>2. REVIEW & PAY</span>
          <span>/</span>
          <span className={step === 3 ? 'text-[#0A0A0A] font-semibold' : ''}>3. RECEIPT</span>
        </div>
      </div>

      {step === 1 && (
        <div className="bg-white border border-divider rounded divide-y divide-divider">
          {plansPage?.content.map((p) => (
            <div key={p.id} className="p-4 flex items-center justify-between gap-4">
              <div>
                <div className="text-sm font-medium text-[#0A0A0A]">{p.name}</div>
                <div className="font-mono text-xs text-neutral-500">
                  {p.speedMbps} Mbps &bull; {p.dataQuotaGb} GB &bull; {p.validityDays} days
                </div>
              </div>
              <div className="flex items-center space-x-4">
                <span className="font-mono font-semibold text-sm">{formatINR(p.effectivePrice)}</span>
                <button
                  type="button"
                  onClick={() => {
                    setSelectedPlanId(p.id);
                    setStep(2);
                  }}
                  className="bg-brand hover:bg-brand-hover text-white text-xs font-medium px-3 py-1.5 rounded"
                >
                  Select
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {step === 2 && selectedPlan && (
        <div className="bg-white border border-divider rounded p-6 space-y-5">
          <div className="flex justify-between items-start border-b border-divider pb-4">
            <div>
              <div className="font-mono text-[10px] text-neutral-400">ORDER SUMMARY</div>
              <h2 className="text-base font-semibold mt-0.5">{selectedPlan.name}</h2>
              <div className="text-xs text-neutral-500 mt-1">
                Account: <span className="font-mono">{profile?.accountNumber}</span> &bull; Circle:{' '}
                <span className="font-mono">{profile?.circleCode}</span>
              </div>
            </div>
            <div className="text-right font-mono">
              <div className="text-xl font-semibold">{formatINR(selectedPlan.effectivePrice)}</div>
              <div className="text-[11px] text-neutral-400">{selectedPlan.validityDays} days validity</div>
            </div>
          </div>

          <div className="flex items-center justify-between text-xs bg-[#FAFAFA] p-3 rounded border border-divider">
            <div className="flex items-center space-x-2 text-neutral-700">
              <ShieldCheck className="w-4 h-4 text-emerald-600" strokeWidth={1.5} />
              <span>Idempotency Key:</span>
            </div>
            <span className="font-mono text-[11px] text-neutral-500">{idempotencyKey.slice(0, 18)}...</span>
          </div>

          <label className="flex items-center space-x-2 text-xs text-neutral-600 cursor-pointer">
            <input
              type="checkbox"
              checked={simulateFailure}
              onChange={(e) => setSimulateFailure(e.target.checked)}
              className="rounded border-divider"
            />
            <span>Simulate mock gateway failure (for testing retry flow)</span>
          </label>

          <div className="flex items-center justify-between pt-2">
            <button
              type="button"
              onClick={() => setStep(1)}
              className="text-xs text-neutral-600 hover:text-[#0A0A0A]"
            >
              Change plan
            </button>
            <button
              type="button"
              disabled={mutation.isPending}
              onClick={() => mutation.mutate()}
              className="bg-brand hover:bg-brand-hover disabled:opacity-50 text-white text-xs font-medium px-5 py-2.5 rounded transition-colors duration-150"
            >
              {mutation.isPending ? 'Processing payment...' : `Confirm & Pay ${formatINR(selectedPlan.effectivePrice)}`}
            </button>
          </div>
        </div>
      )}

      {step === 3 && receipt && (
        <div className="bg-white border border-divider rounded p-6 space-y-5">
          {receipt.status === 'SUCCESS' ? (
            <div className="flex items-start space-x-3">
              <CheckCircle2 className="w-5 h-5 text-emerald-600 mt-0.5" strokeWidth={1.5} />
              <div>
                <h2 className="text-base font-semibold text-[#0A0A0A]">Recharge Confirmed</h2>
                <p className="text-xs text-neutral-500">Your broadband plan has been provisioned.</p>
              </div>
            </div>
          ) : (
            <div className="flex items-start space-x-3">
              <AlertTriangle className="w-5 h-5 text-red-600 mt-0.5" strokeWidth={1.5} />
              <div>
                <h2 className="text-base font-semibold text-red-900">Payment Failed</h2>
                <p className="text-xs text-neutral-500">Mock gateway declined the transaction. No amount was charged.</p>
              </div>
            </div>
          )}

          <div className="border-t border-divider pt-4 space-y-2 text-xs">
            <div className="flex justify-between">
              <span className="text-neutral-500">Payment Reference</span>
              <span className="font-mono font-medium">{receipt.paymentRef}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-neutral-500">Plan</span>
              <span className="font-medium">{receipt.planName}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-neutral-500">Amount</span>
              <span className="font-mono font-medium">{formatINR(receipt.amount)}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-neutral-500">Timestamp (IST)</span>
              <span className="font-mono">{formatIST(receipt.createdAt)}</span>
            </div>
          </div>

          <div className="flex items-center space-x-3 pt-2">
            {receipt.status === 'FAILED' ? (
              <button
                type="button"
                onClick={startNewAttempt}
                className="bg-brand hover:bg-brand-hover text-white text-xs font-medium px-4 py-2 rounded"
              >
                Retry payment
              </button>
            ) : (
              <Link to="/" className="bg-neutral-900 text-white text-xs font-medium px-4 py-2 rounded">
                Back to overview
              </Link>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
