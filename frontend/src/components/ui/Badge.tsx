import { formatEnumLabel } from '../../lib/utils';

type Tone = 'slate' | 'indigo' | 'emerald' | 'amber' | 'rose' | 'blue';

const toneClasses: Record<Tone, string> = {
  slate: 'bg-slate-100 text-slate-700 border-slate-200',
  indigo: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  emerald: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  amber: 'bg-amber-50 text-amber-700 border-amber-200',
  rose: 'bg-rose-50 text-rose-700 border-rose-200',
  blue: 'bg-blue-50 text-blue-700 border-blue-200',
};

const statusToneMap: Record<string, Tone> = {
  OPEN: 'emerald',
  ACTIVE: 'emerald',
  ACCEPTED: 'emerald',
  OFFERED: 'emerald',
  COMPLETED: 'emerald',
  PUBLIC: 'emerald',

  PENDING: 'amber',
  INTERVIEW: 'amber',
  IN_PROGRESS: 'amber',
  DRAFT: 'amber',

  REVIEWING: 'blue',
  SHORTLISTED: 'blue',
  CONNECTIONS_ONLY: 'blue',
  REMOTE: 'indigo',
  HYBRID: 'indigo',
  ONSITE: 'slate',

  REJECTED: 'rose',
  CLOSED: 'rose',
  REMOVED: 'rose',
  WITHDRAWN: 'slate',
  PRIVATE: 'slate',
  NOT_STARTED: 'slate',

  OWNER: 'indigo',
  ADMIN: 'blue',
  RECRUITER: 'slate',
};

export function Badge({
  children,
  tone = 'slate',
  className = '',
}: {
  children: React.ReactNode;
  tone?: Tone;
  className?: string;
}) {
  return (
    <span
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-medium whitespace-nowrap ${toneClasses[tone]} ${className}`}
    >
      {children}
    </span>
  );
}

export function StatusBadge({ status }: { status: string }) {
  const tone = statusToneMap[status] ?? 'slate';
  return <Badge tone={tone}>{formatEnumLabel(status)}</Badge>;
}
