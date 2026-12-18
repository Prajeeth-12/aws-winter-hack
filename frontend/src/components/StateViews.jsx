import { AlertCircle, Inbox, Loader2 } from 'lucide-react';

export function LoadingState({ message = 'Loading operational data...' }) {
  return (
    <div className="flex flex-col items-center justify-center rounded-xl border border-[#E2E0D8] bg-white px-6 py-16 text-center">
      <Loader2 className="h-6 w-6 animate-spin text-[#1B4332]" aria-hidden="true" />
      <p className="mt-3 text-sm font-medium text-[#5A5D57]">{message}</p>
    </div>
  );
}

export function EmptyState({ icon: Icon = Inbox, title, description, action }) {
  return (
    <div className="flex flex-col items-center justify-center rounded-xl border border-dashed border-[#D3D0C5] bg-white/70 px-6 py-14 text-center">
      <div className="flex h-11 w-11 items-center justify-center rounded-full bg-[#EFECE3] text-[#1B4332]">
        <Icon className="h-5 w-5" aria-hidden="true" />
      </div>
      <h3 className="mt-4 text-base font-semibold text-[#1A1C19]">{title}</h3>
      {description && <p className="mt-1 max-w-md text-sm text-[#5A5D57]">{description}</p>}
      {action && <div className="mt-5">{action}</div>}
    </div>
  );
}

export function ErrorBanner({ message, onDismiss }) {
  if (!message) return null;
  return (
    <div
      role="alert"
      className="flex items-start justify-between gap-3 rounded-lg border border-[#FECACA] bg-[#FEF2F2] px-4 py-3 text-sm text-[#991B1B]"
    >
      <div className="flex items-start gap-2.5">
        <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
        <span>{message}</span>
      </div>
      {onDismiss && (
        <button
          type="button"
          onClick={onDismiss}
          className="text-xs font-semibold underline hover:text-[#7F1D1D]"
        >
          Dismiss
        </button>
      )}
    </div>
  );
}

export function StatCard({ label, value, hint, accent = 'pine' }) {
  const accentBar =
    accent === 'terracotta'
      ? 'bg-[#C2410C]'
      : accent === 'amber'
        ? 'bg-[#B45309]'
        : 'bg-[#1B4332]';

  return (
    <div className="relative overflow-hidden rounded-xl border border-[#E2E0D8] bg-white p-5">
      <div className={`absolute top-0 left-0 h-full w-1 ${accentBar}`} aria-hidden="true" />
      <p className="text-xs font-semibold tracking-wider text-[#5A5D57] uppercase">{label}</p>
      <p className="font-mono-num mt-2 text-3xl font-semibold text-[#1A1C19]">{value}</p>
      {hint && <p className="mt-1 text-xs text-[#6B6E68]">{hint}</p>}
    </div>
  );
}
