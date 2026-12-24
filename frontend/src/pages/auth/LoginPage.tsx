import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { authApi } from '../../api/auth';
import { ApiClientError, toApiError } from '../../lib/apiClient';
import { useAuth } from '../../context/AuthContext';
import { AuthLayout } from '../../components/layout/AuthLayout';
import { Button } from '../../components/ui/Button';
import { Input, PasswordInput } from '../../components/ui/FormField';
import { ErrorBanner } from '../../components/ui/Feedback';

export function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<ApiClientError | null>(null);
  const [loading, setLoading] = useState(false);

  const { setAuth } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = (location.state as { from?: { pathname?: string } } | null)?.from?.pathname || '/feed';

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const auth = await authApi.login({ email, password });
      setAuth(auth);
      navigate(redirectTo, { replace: true });
    } catch (err) {
      setError(toApiError(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout
      title="Welcome Professional"
      subtitle="Access your curated dashboard and take the next leap."
      footer={
        <div className="space-y-0.5">
          <p className="text-xs text-slate-500">New to Rockskay?</p>
          <Link
            to="/register"
            className="text-xs font-bold tracking-wide text-navy-700 uppercase hover:underline"
          >
            Create free account
          </Link>
        </div>
      }
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        {error && (
          <div className="space-y-2">
            <ErrorBanner message={error.message} errors={error.errors} />
            {error.status === 403 && error.message.toLowerCase().includes('verify') && (
              <Link
                to={`/verify-email?email=${encodeURIComponent(email)}`}
                className="block text-xs font-medium text-navy-700 hover:underline"
              >
                Verify your email address →
              </Link>
            )}
          </div>
        )}

        <Input
          label="Email"
          name="email"
          type="email"
          autoComplete="username"
          spellCheck={false}
          required
          enterKeyHint="next"
          placeholder="email@rockskay.com"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          className="rounded-xl border-slate-200 bg-slate-50"
        />

        <div>
          <PasswordInput
            label="Password"
            name="password"
            autoComplete="current-password"
            required
            enterKeyHint="done"
            placeholder="••••••••••"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            className="rounded-xl border-slate-200 bg-slate-50"
          />
          <div className="mt-2 text-right">
            <Link
              to="/forgot-password"
              className="text-[11px] font-bold tracking-wider text-navy-700 uppercase hover:underline"
            >
              Forgot password?
            </Link>
          </div>
        </div>

        <Button
          type="submit"
          size="lg"
          loading={loading}
          className="mt-2 w-full rounded-xl text-xs font-bold tracking-widest uppercase shadow-md shadow-navy-900/20"
        >
          Sign in
        </Button>
      </form>
    </AuthLayout>
  );
}
