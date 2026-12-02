const STYLE_MAP: Record<string, string> = {
  ACTIVE: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  SUCCESS: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  RESOLVED: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  CLOSED: 'bg-neutral-100 text-neutral-700 border-neutral-200',
  OPEN: 'bg-amber-50 text-amber-800 border-amber-200',
  IN_PROGRESS: 'bg-blue-50 text-blue-800 border-blue-200',
  DUPLICATE: 'bg-neutral-100 text-neutral-600 border-neutral-300',
  FAILED: 'bg-red-50 text-red-800 border-red-200',
  DELETED: 'bg-red-50 text-red-800 border-red-200',
  NEEDS_REVIEW: 'bg-amber-50 text-amber-800 border-amber-200',
};

export function StatusBadge({ status, label }: { status: string; label?: string }) {
  const cls = STYLE_MAP[status.toUpperCase()] ?? 'bg-neutral-100 text-neutral-700 border-neutral-200';
  return (
    <span className={`inline-block font-mono text-[10px] font-medium px-2 py-0.5 rounded border ${cls}`}>
      {label ?? status}
    </span>
  );
}
