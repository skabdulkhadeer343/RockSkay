import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authApi } from '../../api/auth';
import { ApiClientError, toApiError } from '../../lib/apiClient';
import { AuthLayout } from '../../components/layout/AuthLayout';
import { Button } from '../../components/ui/Button';
import { Input, PasswordInput } from '../../components/ui/FormField';
import { ErrorBanner } from '../../components/ui/Feedback';
import { useToast } from '../../context/ToastContext';

export function RegisterPage() {
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState<'ROLE_USER' | 'ROLE_RECRUITER'>('ROLE_USER');
  const [error, setError] = useState<ApiClientError | null>(null);
  const [loading, setLoading] = useState(false);


  const navigate = useNavigate();
  const { showToast } = useToast();

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const res = await authApi.register({ firstName, lastName, email, password, role });
      try {
        await authApi.sendEmailVerificationOtp(res.email);
      } catch {
        // User can also click "Resend OTP" on the verify page
      }
      showToast('Account created! Please verify your email.', 'info');
      navigate(`/verify-email?email=${encodeURIComponent(res.email)}`);
    } catch (err) {
      setError(toApiError(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout title="Create your account" subtitle="Join RockSkay as a job seeker or recruiter">
      <form onSubmit={handleSubmit} className="space-y-4">
        {error && <ErrorBanner message={error.message} errors={error.errors} />}

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            label="First name"
            name="firstName"
            autoComplete="given-name"
            required
            value={firstName}
            onChange={(e) => setFirstName(e.target.value)}
          />
          <Input
            label="Last name"
            name="lastName"
            autoComplete="family-name"
            required
            value={lastName}
            onChange={(e) => setLastName(e.target.value)}
          />
        </div>

        <Input
          label="Email address"
          name="email"
          type="email"
          autoComplete="username"
          spellCheck={false}
          required
          placeholder="you@example.com"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
        />

        <PasswordInput
          label="Password"
          name="password"
          autoComplete="new-password"
          minLength={8}
          hint="At least 8 characters."
          required
          value={password}
          onChange={(e) => setPassword(e.target.value)}
        />

        <fieldset>
          <legend className="mb-1.5 text-sm font-medium text-slate-700">I am joining as</legend>
          <div className="grid grid-cols-2 gap-3">
            <label
              className={`flex cursor-pointer items-center gap-2 rounded-lg border px-3 py-2.5 text-sm font-medium transition-colors ${role === 'ROLE_USER'
                ? 'border-indigo-600 bg-indigo-50 text-indigo-700'
                : 'border-slate-300 text-slate-700 hover:bg-slate-50'
                }`}
            >
              <input
                type="radio"
                name="role"
                value="ROLE_USER"
                checked={role === 'ROLE_USER'}
                onChange={() => setRole('ROLE_USER')}
                className="accent-indigo-600"
              />
              Job Seeker
            </label>
            <label
              className={`flex cursor-pointer items-center gap-2 rounded-lg border px-3 py-2.5 text-sm font-medium transition-colors ${role === 'ROLE_RECRUITER'
                ? 'border-indigo-600 bg-indigo-50 text-indigo-700'
                : 'border-slate-300 text-slate-700 hover:bg-slate-50'
                }`}
            >
              <input
                type="radio"
                name="role"
                value="ROLE_RECRUITER"
                checked={role === 'ROLE_RECRUITER'}
                onChange={() => setRole('ROLE_RECRUITER')}
                className="accent-indigo-600"
              />
              Recruiter
            </label>
          </div>
        </fieldset>

        <Button type="submit" size="lg" loading={loading} className="w-full">
          Create account
        </Button>

        <p className="pt-2 text-center text-sm text-slate-600">
          Already have an account?{' '}
          <Link to="/login" className="font-medium text-indigo-600 hover:underline">
            Sign in
          </Link>
        </p>
      </form>
    </AuthLayout>
  );
}
