import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Info, Plus } from 'lucide-react';
import { complaintsApi, subscribersApi } from '../../api/endpoints';
import { extractApiError } from '../../api/client';
import { useToast } from '../../context/ToastContext';
import { StatusBadge } from '../../components/common/StatusBadge';
import { formatIST } from '../../utils/format';

const complaintSchema = z.object({
  category: z.string().min(2, 'Select a category'),
  towerCode: z.string().optional(),
  description: z.string().min(10, 'Description must be at least 10 characters').max(1000),
});

type ComplaintForm = z.infer<typeof complaintSchema>;

export function SubscriberComplaintsPage({ defaultNew = false }: { defaultNew?: boolean }) {
  const { showToast } = useToast();
  const queryClient = useQueryClient();
  const [showForm, setShowForm] = useState(defaultNew);
  const [duplicateBanner, setDuplicateBanner] = useState<{ parentId: number; status: string } | null>(null);

  const { data: profile } = useQuery({
    queryKey: ['subscriber', 'me'],
    queryFn: subscribersApi.me,
  });

  const { data: complaintsPage, isLoading } = useQuery({
    queryKey: ['complaints', 'me'],
    queryFn: () => complaintsApi.myList({ page: 0, size: 20 }),
  });

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<ComplaintForm>({
    resolver: zodResolver(complaintSchema),
    defaultValues: { category: 'LOS_RED_LIGHT' },
  });

  const createMutation = useMutation({
    mutationFn: (form: ComplaintForm) => {
      if (!profile) throw new Error('Subscriber profile not loaded');
      return complaintsApi.create({
        subscriberId: profile.id,
        category: form.category,
        towerCode: form.towerCode || undefined,
        description: form.description,
        source: 'WEB',
      });
    },
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['complaints', 'me'] });
      reset();
      if (created.duplicateOf) {
        setDuplicateBanner({ parentId: created.duplicateOf, status: created.status });
      } else {
        setDuplicateBanner(null);
        setShowForm(false);
        showToast(`Complaint #${created.id} logged with NOC.`, 'success');
      }
    },
    onError: (err) => {
      const parsed = extractApiError(err);
      showToast(parsed.message, 'error', parsed.requestId);
    },
  });

  return (
    <div className="space-y-6">
      <div className="border-b border-divider pb-4 flex items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Network Complaints</h1>
          <p className="text-xs text-neutral-500 mt-1">
            Report fibre outages, speed drops, or hardware faults and track NOC resolution.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowForm(!showForm)}
          className="inline-flex items-center space-x-1.5 bg-brand hover:bg-brand-hover text-white text-xs font-medium px-3.5 py-2 rounded"
        >
          <Plus className="w-3.5 h-3.5" strokeWidth={1.5} />
          <span>{showForm ? 'Close form' : 'Report issue'}</span>
        </button>
      </div>

      {duplicateBanner && (
        <div role="status" className="bg-amber-50 border border-amber-200 rounded p-4 flex items-start space-x-3 text-xs text-amber-900">
          <Info className="w-4 h-4 shrink-0 mt-0.5" strokeWidth={1.5} />
          <div>
            <div className="font-semibold">
              We already have an open report for this issue; yours has been linked to it.
            </div>
            <div className="mt-1 font-mono text-[11px]">
              Master Ticket: #{duplicateBanner.parentId} &bull; Shared Status: {duplicateBanner.status}
            </div>
          </div>
        </div>
      )}

      {showForm && (
        <form
          onSubmit={handleSubmit((d) => createMutation.mutate(d))}
          className="bg-white border border-divider rounded p-6 space-y-4 max-w-xl"
        >
          <h2 className="text-sm font-semibold">Log New Network Fault</h2>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1">
              <label htmlFor="c-cat" className="block text-xs font-medium text-neutral-700">Category</label>
              <select id="c-cat" {...register('category')} className="w-full px-3 py-2 text-xs border border-divider rounded bg-white">
                <option value="LOS_RED_LIGHT">LOS Red Light (Fiber Cut)</option>
                <option value="SLOW_SPEED">Slow Speed / High Latency</option>
                <option value="FREQUENT_DISCONNECT">Frequent Disconnections</option>
                <option value="BILLING_DISPUTE">Billing / Recharge Issue</option>
              </select>
            </div>
            <div className="space-y-1">
              <label htmlFor="c-tower" className="block text-xs font-medium text-neutral-700">Tower Code (optional)</label>
              <input
                id="c-tower"
                placeholder="e.g. NOIDA-SEC62-01"
                {...register('towerCode')}
                className="w-full px-3 py-2 text-xs border border-divider rounded font-mono"
              />
            </div>
          </div>

          <div className="space-y-1">
            <label htmlFor="c-desc" className="block text-xs font-medium text-neutral-700">Description</label>
            <textarea
              id="c-desc"
              rows={3}
              placeholder="Describe the issue (minimum 10 characters)..."
              {...register('description')}
              className="w-full px-3 py-2 text-xs border border-divider rounded"
            />
            {errors.description && <p className="text-[11px] text-red-600">{errors.description.message}</p>}
          </div>

          <button
            type="submit"
            disabled={isSubmitting || createMutation.isPending}
            className="bg-brand hover:bg-brand-hover disabled:opacity-50 text-white text-xs font-medium px-4 py-2 rounded"
          >
            {createMutation.isPending ? 'Submitting...' : 'Submit complaint'}
          </button>
        </form>
      )}

      {/* Complaints List */}
      <div className="bg-white border border-divider rounded divide-y divide-divider">
        {isLoading ? (
          <div className="p-6 text-xs font-mono text-neutral-400">LOADING COMPLAINTS...</div>
        ) : complaintsPage?.content.length === 0 ? (
          <div className="p-8 text-center text-xs text-neutral-500">
            No complaints logged yet. <Link to="/complaints/new" onClick={() => setShowForm(true)} className="text-brand hover:underline">Report an issue</Link>.
          </div>
        ) : (
          complaintsPage?.content.map((c) => (
            <div key={c.id} className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <div className="space-y-1">
                <div className="flex items-center space-x-2">
                  <span className="font-mono text-xs font-medium text-[#0A0A0A]">#{c.id}</span>
                  <span className="font-mono text-xs text-neutral-600">{c.category}</span>
                  <StatusBadge status={c.status} />
                  {c.duplicateOf && (
                    <span className="font-mono text-[10px] text-neutral-500">
                      Linked to #{c.duplicateOf}
                    </span>
                  )}
                </div>
                <p className="text-xs text-neutral-700">{c.description}</p>
                {c.resolutionNote && (
                  <p className="text-[11px] text-emerald-800 bg-emerald-50 px-2 py-1 rounded inline-block">
                    NOC Note: {c.resolutionNote}
                  </p>
                )}
              </div>
              <div className="text-right font-mono text-[11px] text-neutral-400 shrink-0">
                <div>{c.source}</div>
                <div>{formatIST(c.createdAt)}</div>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
