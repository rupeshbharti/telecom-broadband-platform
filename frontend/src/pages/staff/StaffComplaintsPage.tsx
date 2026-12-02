import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, GitMerge } from 'lucide-react';
import { complaintsApi } from '../../api/endpoints';
import { extractApiError } from '../../api/client';
import { useToast } from '../../context/ToastContext';
import { StatusBadge } from '../../components/common/StatusBadge';
import { formatIST } from '../../utils/format';

export function StaffComplaintsPage() {
  const [status, setStatus] = useState('');
  const [source, setSource] = useState('');
  const [q, setQ] = useState('');

  const { data, isLoading } = useQuery({
    queryKey: ['staff', 'complaints', status, source, q],
    queryFn: () =>
      complaintsApi.search({
        status: status || undefined,
        source: source || undefined,
        q: q || undefined,
        size: 30,
      }),
  });

  return (
    <div className="space-y-6">
      <div className="border-b border-divider pb-4 flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">NOC Complaint Queue</h1>
          <p className="text-xs text-neutral-500 mt-1">Triage open faults, add resolution notes, and merge duplicates.</p>
        </div>

        <div className="flex flex-wrap gap-2">
          <input
            type="text"
            placeholder="Search description..."
            value={q}
            onChange={(e) => setQ(e.target.value)}
            className="px-3 py-1.5 text-xs border border-divider rounded bg-white"
          />
          <select
            aria-label="Filter by status"
            value={status}
            onChange={(e) => setStatus(e.target.value)}
            className="px-3 py-1.5 text-xs border border-divider rounded bg-white font-mono"
          >
            <option value="">ALL STATUS</option>
            <option value="OPEN">OPEN</option>
            <option value="IN_PROGRESS">IN_PROGRESS</option>
            <option value="RESOLVED">RESOLVED</option>
            <option value="CLOSED">CLOSED</option>
            <option value="DUPLICATE">DUPLICATE</option>
          </select>
          <select
            aria-label="Filter by source"
            value={source}
            onChange={(e) => setSource(e.target.value)}
            className="px-3 py-1.5 text-xs border border-divider rounded bg-white font-mono"
          >
            <option value="">ALL SOURCES</option>
            <option value="WEB">WEB</option>
            <option value="APP">APP</option>
            <option value="CALL_CENTRE">CALL_CENTRE</option>
          </select>
        </div>
      </div>

      <div className="bg-white border border-divider rounded overflow-x-auto">
        <table className="w-full text-left border-collapse text-xs">
          <thead>
            <tr className="border-b border-divider bg-neutral-50 font-mono text-[11px] text-neutral-500 uppercase">
              <th className="py-3 px-4">ID</th>
              <th className="py-3 px-4">Subscriber</th>
              <th className="py-3 px-4">Category</th>
              <th className="py-3 px-4">Source</th>
              <th className="py-3 px-4">Status</th>
              <th className="py-3 px-4">Created (IST)</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-divider">
            {isLoading ? (
              <tr>
                <td colSpan={6} className="p-6 font-mono text-neutral-400">LOADING QUEUE...</td>
              </tr>
            ) : data?.content.length === 0 ? (
              <tr>
                <td colSpan={6} className="p-6 text-neutral-500">No complaints match the active filters.</td>
              </tr>
            ) : (
              data?.content.map((c) => (
                <tr key={c.id} className="hover:bg-neutral-50">
                  <td className="py-3 px-4 font-mono">
                    <Link to={`/staff/complaints/${c.id}`} className="text-brand hover:underline font-medium">
                      #{c.id}
                    </Link>
                  </td>
                  <td className="py-3 px-4 font-medium">{c.subscriberName}</td>
                  <td className="py-3 px-4 font-mono">{c.category}</td>
                  <td className="py-3 px-4 font-mono text-[11px]">{c.source}</td>
                  <td className="py-3 px-4">
                    <StatusBadge status={c.status} />
                  </td>
                  <td className="py-3 px-4 font-mono text-neutral-500">{formatIST(c.createdAt)}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function StaffComplaintDetailPage() {
  const { id } = useParams();
  const complaintId = Number(id);
  const { showToast } = useToast();
  const queryClient = useQueryClient();

  const [newStatus, setNewStatus] = useState('IN_PROGRESS');
  const [note, setNote] = useState('');
  const [mergeParentId, setMergeParentId] = useState('');

  const { data: complaint, isLoading } = useQuery({
    queryKey: ['staff', 'complaint', complaintId],
    queryFn: () => complaintsApi.detail(complaintId),
  });

  const statusMutation = useMutation({
    mutationFn: () => {
      if (!complaint) throw new Error('Missing complaint');
      return complaintsApi.updateStatus(complaint.id, {
        status: newStatus,
        resolutionNote: note,
        version: complaint.version,
      });
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['staff', 'complaint', complaintId] });
      setNote('');
      showToast('Complaint status updated.', 'success');
    },
    onError: (err) => {
      const parsed = extractApiError(err);
      showToast(parsed.message, 'error', parsed.requestId);
    },
  });

  const mergeMutation = useMutation({
    mutationFn: () =>
      complaintsApi.merge(complaintId, {
        parentComplaintId: Number(mergeParentId),
        note: 'Merged via NOC triage',
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['staff', 'complaint', complaintId] });
      setMergeParentId('');
      showToast('Complaint merged into parent ticket.', 'success');
    },
    onError: (err) => {
      const parsed = extractApiError(err);
      showToast(parsed.message, 'error', parsed.requestId);
    },
  });

  if (isLoading) return <div className="text-xs font-mono text-neutral-500">LOADING TICKET...</div>;
  if (!complaint) return <div className="text-xs text-red-700">Complaint not found.</div>;

  return (
    <div className="space-y-6 max-w-3xl">
      <div>
        <Link to="/staff/complaints" className="inline-flex items-center space-x-1 text-xs text-neutral-500 hover:text-[#0A0A0A] mb-2">
          <ArrowLeft className="w-3.5 h-3.5" strokeWidth={1.5} />
          <span>Back to queue</span>
        </Link>
        <div className="flex items-center space-x-3">
          <h1 className="text-2xl font-semibold tracking-tight font-mono">Ticket #{complaint.id}</h1>
          <StatusBadge status={complaint.status} />
        </div>
        <p className="text-xs text-neutral-500 mt-1">
          Subscriber: {complaint.subscriberName} &bull; Source: <span className="font-mono">{complaint.source}</span> &bull; Tower:{' '}
          <span className="font-mono">{complaint.towerCode ?? complaint.rawTowerCode ?? 'N/A'}</span>
        </p>
      </div>

      <div className="bg-white border border-divider rounded p-5 space-y-2 text-xs">
        <div className="font-mono text-[10px] text-neutral-400">DESCRIPTION ({complaint.category})</div>
        <p className="text-neutral-800 leading-relaxed">{complaint.description}</p>
        {complaint.resolutionNote && (
          <div className="pt-2 text-emerald-800">Resolution note: {complaint.resolutionNote}</div>
        )}
      </div>

      {/* Linked Duplicates */}
      {complaint.linkedDuplicates?.length > 0 && (
        <div className="bg-white border border-divider rounded p-5 space-y-2">
          <h2 className="text-xs font-semibold">Linked Duplicate Reports ({complaint.linkedDuplicates.length})</h2>
          <div className="divide-y divide-divider text-xs">
            {complaint.linkedDuplicates.map((d) => (
              <div key={d.id} className="py-2 flex justify-between">
                <span className="font-mono">#{d.id} ({d.source})</span>
                <span className="text-neutral-600">{d.description}</span>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Update Status */}
      <div className="bg-white border border-divider rounded p-5 space-y-4">
        <h2 className="text-sm font-semibold">Update Ticket Status</h2>
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <select
            value={newStatus}
            onChange={(e) => setNewStatus(e.target.value)}
            className="px-3 py-2 text-xs border border-divider rounded bg-white font-mono"
          >
            <option value="OPEN">OPEN</option>
            <option value="IN_PROGRESS">IN_PROGRESS</option>
            <option value="RESOLVED">RESOLVED</option>
            <option value="CLOSED">CLOSED</option>
          </select>
          <input
            type="text"
            placeholder="Resolution note (min 5 chars)..."
            value={note}
            onChange={(e) => setNote(e.target.value)}
            className="sm:col-span-2 px-3 py-2 text-xs border border-divider rounded"
          />
        </div>
        <button
          type="button"
          disabled={note.trim().length < 5 || statusMutation.isPending}
          onClick={() => statusMutation.mutate()}
          className="bg-brand hover:bg-brand-hover disabled:opacity-50 text-white text-xs font-medium px-4 py-2 rounded"
        >
          Save status
        </button>
      </div>

      {/* Manual Merge */}
      <div className="bg-white border border-divider rounded p-5 space-y-3">
        <div className="flex items-center space-x-2 text-sm font-semibold">
          <GitMerge className="w-4 h-4 text-neutral-600" strokeWidth={1.5} />
          <span>Merge as Duplicate</span>
        </div>
        <div className="flex items-center gap-3">
          <input
            type="number"
            placeholder="Parent Ticket ID"
            value={mergeParentId}
            onChange={(e) => setMergeParentId(e.target.value)}
            className="px-3 py-2 text-xs border border-divider rounded font-mono w-44"
          />
          <button
            type="button"
            disabled={!mergeParentId || mergeMutation.isPending}
            onClick={() => mergeMutation.mutate()}
            className="bg-neutral-900 hover:bg-neutral-800 disabled:opacity-50 text-white text-xs font-medium px-4 py-2 rounded"
          >
            Merge into parent
          </button>
        </div>
      </div>
    </div>
  );
}
