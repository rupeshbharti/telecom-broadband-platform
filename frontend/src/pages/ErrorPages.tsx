import { Link } from 'react-router-dom';

export function ForbiddenPage() {
  return (
    <div className="min-h-screen bg-[#FAFAFA] flex items-center justify-center p-6">
      <div className="max-w-md w-full bg-white border border-divider rounded p-8 space-y-4">
        <div className="font-mono text-xs text-neutral-400">HTTP 403</div>
        <h1 className="text-xl font-semibold text-[#0A0A0A] tracking-tight">Access restricted</h1>
        <p className="text-xs text-neutral-600 leading-relaxed">
          Your current role does not have permission to view this section.
        </p>
        <Link
          to="/"
          className="inline-block bg-neutral-900 text-white text-xs font-medium px-4 py-2 rounded"
        >
          Return to home
        </Link>
      </div>
    </div>
  );
}

export function NotFoundPage() {
  return (
    <div className="min-h-screen bg-[#FAFAFA] flex items-center justify-center p-6">
      <div className="max-w-md w-full bg-white border border-divider rounded p-8 space-y-4">
        <div className="font-mono text-xs text-neutral-400">HTTP 404</div>
        <h1 className="text-xl font-semibold text-[#0A0A0A] tracking-tight">Page not found</h1>
        <p className="text-xs text-neutral-600 leading-relaxed">
          The requested route does not exist on this portal.
        </p>
        <Link
          to="/"
          className="inline-block bg-neutral-900 text-white text-xs font-medium px-4 py-2 rounded"
        >
          Return to home
        </Link>
      </div>
    </div>
  );
}
