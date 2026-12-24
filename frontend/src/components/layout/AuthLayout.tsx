import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { TrendingUp } from 'lucide-react';

export function AuthLayout({
  title,
  subtitle,
  children,
  footer,
}: {
  title: string;
  subtitle: string;
  children: ReactNode;
  footer?: ReactNode;
}) {
  return (
    <div className="min-h-screen bg-slate-100 p-0 sm:p-4 lg:p-6">
      <div className="mx-auto grid min-h-screen max-w-6xl overflow-hidden bg-white shadow-xl sm:min-h-[calc(100vh-2rem)] sm:rounded-3xl lg:min-h-[calc(100vh-3rem)] lg:grid-cols-2">
        {/* Left pane: Brand & Form */}
        <div className="flex flex-col justify-between px-6 py-8 sm:px-12 sm:py-10 lg:px-14">
          <div className="flex-1 flex flex-col justify-center">
            <Link to="/login" className="mb-8 inline-flex items-center gap-3 self-start">
              <img
                src="/assets/rockskay-logo.png"
                alt="RockSkay crest"
                className="h-14 w-auto object-contain"
              />
              <div className="leading-tight">
                <span className="font-display block text-2xl font-extrabold tracking-tight text-navy-700">
                  ROCKSKAY
                </span>
                <span className="block font-serif text-xs italic tracking-wide text-gold-600">
                  Your Future Awaits
                </span>
              </div>
            </Link>

            <div className="max-w-md">
              <h1 className="font-display text-4xl font-black leading-[1.08] tracking-tight text-navy-950 sm:text-[42px]">
                {title}
              </h1>
              <p className="mt-3 text-base font-medium leading-relaxed text-slate-500">{subtitle}</p>

              <div className="mt-8">{children}</div>
            </div>
          </div>

          <div className="mt-8 flex flex-wrap items-center justify-between gap-4 border-t border-slate-100 pt-5 text-xs">
            <div>{footer}</div>
            <div className="flex items-center gap-4 text-[11px] font-medium tracking-wider text-slate-400 uppercase">
              <span>Support</span>
              <span>Privacy</span>
            </div>
          </div>
        </div>

        {/* Right pane: Deep Navy Hero Card (matches RockSkay brand mockup) */}
        <aside className="hidden bg-navy-950 p-6 lg:flex lg:items-stretch">
          <div
            className="relative flex w-full flex-col justify-between overflow-hidden rounded-2xl p-10 text-white"
            style={{
              background:
                'radial-gradient(circle at 15% 18%, #214685 0%, #102549 48%, #071020 100%)',
            }}
          >
            <div className="pt-8">
              <h2 className="font-display text-4xl font-black leading-[1.06] tracking-tight uppercase">
                Find Your <span className="text-gold-500">Peak</span>
                <br />
                Performance
              </h2>
              <div className="mt-5 h-1 w-14 rounded-full bg-gold-500" />
              <p className="mt-6 max-w-sm text-sm leading-relaxed text-slate-200/85">
                OTP-verified resumes, privacy-first networking, and direct recruiter pipelines
                designed to connect talent with hiring teams securely.
              </p>
            </div>

            {/* Bottom glassmorphic highlight cards */}
            <div className="relative mt-10 pb-2">
              <div className="relative z-10 -mb-5 inline-flex items-center gap-3 rounded-xl border border-white/10 bg-navy-950/85 px-4 py-2.5 shadow-xl backdrop-blur">
                <img
                  src="/assets/rockskay-logo.png"
                  alt=""
                  className="h-9 w-9 object-contain"
                />
                <div>
                  <p className="text-[11px] font-bold tracking-wider text-white uppercase">
                    Verified Security
                  </p>
                  <p className="text-[11px] text-slate-300/80">
                    OTP-gated resumes &amp; audit logs
                  </p>
                </div>
              </div>

              <div className="ml-auto w-full max-w-xs rounded-2xl border border-white/10 bg-slate-900/65 p-5 shadow-2xl backdrop-blur">
                <div className="flex items-start justify-between">
                  <div>
                    <p className="text-2xl font-extrabold text-gold-500">3 Layers</p>
                    <p className="text-[10px] font-semibold tracking-widest text-slate-400 uppercase">
                      Protection Built In
                    </p>
                  </div>
                  <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-gold-500/15 text-gold-400">
                    <TrendingUp className="h-4 w-4" />
                  </div>
                </div>

                <div className="mt-5 space-y-3">
                  <div>
                    <div className="mb-1 flex justify-between text-[10px] font-semibold tracking-wider text-slate-300 uppercase">
                      <span>Privacy Controls</span>
                      <span>8 Sections</span>
                    </div>
                    <div className="h-1.5 w-full overflow-hidden rounded-full bg-white/10">
                      <div className="h-full w-[94%] rounded-full bg-gold-500" />
                    </div>
                  </div>
                  <div>
                    <div className="mb-1 flex justify-between text-[10px] font-semibold tracking-wider text-slate-300 uppercase">
                      <span>Rate-Limited Auth</span>
                      <span>Redis Lua</span>
                    </div>
                    <div className="h-1.5 w-full overflow-hidden rounded-full bg-white/10">
                      <div className="h-full w-[88%] rounded-full bg-sky-400" />
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </aside>
      </div>
    </div>
  );
}
