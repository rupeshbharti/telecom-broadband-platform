import { createContext, useContext, useState, ReactNode, useCallback } from 'react';
import { X, Copy, Check } from 'lucide-react';

interface ToastItem {
  id: string;
  type: 'info' | 'success' | 'error';
  message: string;
  requestId?: string;
}

interface ToastContextValue {
  showToast: (message: string, type?: 'info' | 'success' | 'error', requestId?: string) => void;
}

const ToastContext = createContext<ToastContextValue | null>(null);

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<ToastItem[]>([]);
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const showToast = useCallback(
    (message: string, type: 'info' | 'success' | 'error' = 'info', requestId?: string) => {
      const id = Math.random().toString(36).slice(2, 9);
      setToasts((prev) => [...prev, { id, type, message, requestId }]);
      setTimeout(() => {
        setToasts((prev) => prev.filter((t) => t.id !== id));
      }, 6000);
    },
    []
  );

  const dismiss = (id: string) => setToasts((prev) => prev.filter((t) => t.id !== id));

  const copyReqId = (reqId: string) => {
    navigator.clipboard.writeText(reqId);
    setCopiedId(reqId);
    setTimeout(() => setCopiedId(null), 2000);
  };

  return (
    <ToastContext.Provider value={{ showToast }}>
      {children}
      <div
        aria-live="polite"
        aria-atomic="true"
        className="fixed bottom-4 right-4 z-50 flex flex-col gap-2 max-w-sm w-full pointer-events-none"
      >
        {toasts.map((t) => (
          <div
            key={t.id}
            role="status"
            className={`pointer-events-auto bg-white border p-3.5 rounded shadow-sm flex items-start justify-between gap-3 text-xs ${
              t.type === 'error'
                ? 'border-red-300 text-red-900'
                : t.type === 'success'
                ? 'border-emerald-300 text-emerald-900'
                : 'border-divider text-[#0A0A0A]'
            }`}
          >
            <div className="space-y-1">
              <div className="font-medium leading-snug">{t.message}</div>
              {t.requestId && (
                <button
                  type="button"
                  onClick={() => copyReqId(t.requestId!)}
                  className="inline-flex items-center space-x-1 font-mono text-[10px] text-neutral-500 hover:text-neutral-900"
                >
                  {copiedId === t.requestId ? (
                    <Check className="w-3 h-3 text-emerald-600" strokeWidth={1.5} />
                  ) : (
                    <Copy className="w-3 h-3" strokeWidth={1.5} />
                  )}
                  <span>Copy support ID: {t.requestId}</span>
                </button>
              )}
            </div>
            <button
              type="button"
              onClick={() => dismiss(t.id)}
              aria-label="Dismiss notification"
              className="text-neutral-400 hover:text-neutral-700"
            >
              <X className="w-3.5 h-3.5" strokeWidth={1.5} />
            </button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast() {
  const ctx = useContext(ToastContext);
  if (!ctx) throw new Error('useToast must be used inside ToastProvider');
  return ctx;
}
