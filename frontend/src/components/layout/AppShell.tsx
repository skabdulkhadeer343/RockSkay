import { useState } from 'react';
import { NavLink, Outlet, useNavigate, Link } from 'react-router-dom';
import {
  Briefcase,
  Building2,
  ClipboardList,
  LogOut,
  Menu,
  Newspaper,
  Settings,
  User,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { Avatar } from '../ui/Feedback';

const navItems = [
  { to: '/feed', label: 'Feed', icon: Newspaper },
  { to: '/jobs', label: 'Jobs', icon: Briefcase },
  { to: '/applications', label: 'Applications', icon: ClipboardList },
  { to: '/network', label: 'Network', icon: Users },
  { to: '/companies', label: 'Companies', icon: Building2 },
];

export function AppShell() {
  const { user, logout, isRecruiter } = useAuth();
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <div className="min-h-screen">
      <header className="sticky top-0 z-30 border-b border-slate-200/75 bg-white/85 backdrop-blur-xl">
        <div
          className="h-[3px] w-full"
          style={{
            backgroundImage: 'linear-gradient(90deg, #091326 0%, #1e407d 55%, #e5b342 100%)',
          }}
          aria-hidden="true"
        />
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-4 px-4 sm:px-6">
          <div className="flex items-center gap-7">
            <Link to="/feed" className="group flex items-center gap-2.5 text-navy-950">
              <img
                src="/assets/rockskay-logo.png"
                alt="RockSkay crest"
                className="h-10 w-auto object-contain transition-transform group-hover:scale-105"
              />
              <div className="leading-none">
                <span className="font-display block text-[17px] font-extrabold tracking-tight text-navy-950">
                  ROCKSKAY
                </span>
                <span className="mt-0.5 block font-serif text-[10px] italic tracking-wide text-gold-600">
                  Your Future Awaits
                </span>
              </div>
            </Link>

            <nav
              aria-label="Primary navigation"
              className="hidden items-center gap-0.5 rounded-full border border-slate-200/70 bg-slate-100/80 p-1 md:flex"
            >
              {navItems.map(({ to, label, icon: Icon }) => (
                <NavLink
                  key={to}
                  to={to}
                  className={({ isActive }) =>
                    `inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-bold tracking-wide transition-all ${
                      isActive
                        ? 'bg-navy-950 text-white shadow-sm'
                        : 'text-slate-600 hover:text-navy-950'
                    }`
                  }
                >
                  <Icon className="h-3.5 w-3.5" aria-hidden="true" />
                  {label}
                </NavLink>
              ))}
            </nav>
          </div>

          <div className="hidden items-center gap-2 md:flex">
            {isRecruiter && (
              <Link
                to="/companies"
                className="rounded-full bg-gold-500 px-3.5 py-1.5 text-[11px] font-extrabold tracking-wider text-navy-950 uppercase shadow-xs transition-colors hover:bg-gold-400"
              >
                Recruiter Hub
              </Link>
            )}
            <NavLink
              to="/profile/me"
              className={({ isActive }) =>
                `inline-flex items-center gap-2 rounded-full border py-1 pr-3 pl-1 text-xs font-bold transition-all ${
                  isActive
                    ? 'border-navy-200 bg-navy-50 text-navy-950'
                    : 'border-slate-200/80 bg-white text-slate-700 hover:border-navy-200 hover:bg-slate-50'
                }`
              }
            >
              <Avatar firstName={user?.firstName} lastName={user?.lastName} size="sm" />
              <span className="max-w-[120px] truncate">{user?.firstName}</span>
            </NavLink>
            <NavLink
              to="/settings"
              aria-label="Settings"
              className={({ isActive }) =>
                `rounded-full border p-2 transition-all ${
                  isActive
                    ? 'border-navy-200 bg-navy-50 text-navy-950'
                    : 'border-transparent text-slate-500 hover:bg-slate-100 hover:text-navy-950'
                }`
              }
            >
              <Settings className="h-4 w-4" />
            </NavLink>
            <button
              type="button"
              onClick={handleLogout}
              aria-label="Sign out"
              className="cursor-pointer rounded-full p-2 text-slate-500 transition-colors hover:bg-rose-50 hover:text-rose-600"
            >
              <LogOut className="h-4 w-4" />
            </button>
          </div>

          <button
            type="button"
            onClick={() => setMenuOpen((o) => !o)}
            aria-expanded={menuOpen}
            aria-label="Toggle navigation menu"
            className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 md:hidden"
          >
            {menuOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>

        {menuOpen && (
          <nav
            aria-label="Mobile navigation"
            className="border-t border-slate-200 bg-white px-4 py-3 md:hidden"
          >
            <div className="flex flex-col gap-1">
              {navItems.map(({ to, label, icon: Icon }) => (
                <NavLink
                  key={to}
                  to={to}
                  onClick={() => setMenuOpen(false)}
                  className={({ isActive }) =>
                    `flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium ${
                      isActive ? 'bg-indigo-50 text-indigo-700' : 'text-slate-700 hover:bg-slate-100'
                    }`
                  }
                >
                  <Icon className="h-4 w-4" />
                  {label}
                </NavLink>
              ))}
              <NavLink
                to="/profile/me"
                onClick={() => setMenuOpen(false)}
                className="flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100"
              >
                <User className="h-4 w-4" />
                My Profile
              </NavLink>
              <NavLink
                to="/settings"
                onClick={() => setMenuOpen(false)}
                className="flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100"
              >
                <Settings className="h-4 w-4" />
                Privacy &amp; Settings
              </NavLink>
              <button
                type="button"
                onClick={handleLogout}
                className="flex items-center gap-2 rounded-lg px-3 py-2 text-left text-sm font-medium text-rose-600 hover:bg-rose-50"
              >
                <LogOut className="h-4 w-4" />
                Sign out
              </button>
            </div>
          </nav>
        )}
      </header>

      <main className="mx-auto max-w-7xl px-4 py-6 sm:px-6">
        <Outlet />
      </main>
    </div>
  );
}
