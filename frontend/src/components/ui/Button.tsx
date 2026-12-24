import type { ButtonHTMLAttributes, ReactNode } from 'react';
import { Loader2 } from 'lucide-react';

type Variant = 'primary' | 'secondary' | 'ghost' | 'danger';
type Size = 'sm' | 'md' | 'lg';

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant;
  size?: Size;
  loading?: boolean;
  children: ReactNode;
}

const variantStyles: Record<Variant, string> = {
  primary:
    'bg-navy-950 text-white shadow-[0_6px_16px_-6px_rgba(9,19,38,0.45)] hover:bg-navy-800 hover:-translate-y-px focus-visible:outline-navy-700 border-transparent',
  secondary:
    'bg-white text-navy-950 hover:bg-slate-50 border-slate-200/90 shadow-xs focus-visible:outline-navy-700',
  ghost:
    'bg-transparent text-slate-600 hover:bg-slate-100/90 hover:text-navy-950 border-transparent focus-visible:outline-navy-700',
  danger:
    'bg-rose-600 text-white shadow-xs hover:bg-rose-700 border-transparent focus-visible:outline-rose-600',
};

const sizeStyles: Record<Size, string> = {
  sm: 'px-3.5 py-1.5 text-xs gap-1.5 rounded-xl',
  md: 'px-4 py-2 text-sm gap-2 rounded-xl min-h-[40px]',
  lg: 'px-5 py-2.5 text-sm gap-2 rounded-xl min-h-[46px]',
};

export function Button({
  variant = 'primary',
  size = 'md',
  loading = false,
  disabled,
  className = '',
  type = 'button',
  children,
  ...props
}: ButtonProps) {
  return (
    <button
      type={type}
      disabled={disabled || loading}
      className={`inline-flex cursor-pointer items-center justify-center border font-semibold tracking-tight transition-all focus-visible:outline-2 focus-visible:outline-offset-2 disabled:cursor-not-allowed disabled:opacity-60 disabled:hover:translate-y-0 ${variantStyles[variant]} ${sizeStyles[size]} ${className}`}
      {...props}
    >
      {loading && <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />}
      {children}
    </button>
  );
}
