import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { authApi } from '../../api/auth';
import { ApiClientError, toApiError } from '../../lib/apiClient';
import { AuthLayout } from '../../components/layout/AuthLayout';
import { Button } from '../../components/ui/Button';
import { Input, OtpInput } from '../../components/ui/FormField';
import { ErrorBanner } from '../../components/ui/Feedback';
import { useToast } from '../../context/ToastContext';

export function VerifyEmailPage() {
  const [params] = useSearchParams();
  const [email, setEmail] = useState(params.get('email') ?? '');
  const [otp, setOtp] = useState('');
  const [cooldown, setCooldown] = useState(0);
  const [error, setError] = useState<ApiClientError | null>(null);
  const [verifying, setVerifying] = useState(false);
  const [sending, setSending] = useState(false);

  const navigate = useNavigate();
  const { showToast } = useToast();

  useEffect(() => {
    if (cooldown <= 0) return;
    const timer = window.setTimeout(() => setCooldown((c) => c - 1), 1000);
    return () => window.clearTimeout(timer);
  }, [cooldown]);

  const handleSendOtp = async () => {
    if (!email) {
      setError(new ApiClientError(400, 'Please enter your email address first.'));
      return;
    }
    setError(null);
    setSending(true);
    try {
      await authApi.sendEmailVerificationOtp(email);
      setCooldown(60);
      showToast('Verification OTP sent to your email.');
    } catch (err) {
      setError(toApiError(err));
    } finally {
      setSending(false);
    }
  };

  const handleVerify = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setVerifying(true);
    try {
      await authApi.verifyEmailOtp(email, otp);
      showToast('Email verified! You can now sign in.');
      navigate('/login');
    } catch (err) {
      setError(toApiError(err));
    } finally {
      setVerifying(false);
    }
  };

  return (
    <AuthLayout title="Verify your email" subtitle="Confirm your email address using the 6-digit code">
      <form onSubmit={handleVerify} className="space-y-4">
        {error && <ErrorBanner message={error.message} errors={error.errors} />}

        <Input
          label="Email address"
          name="email"
          type="email"
          autoComplete="username"
          spellCheck={false}
          required
          value={email}
          onChange={(e) => setEmail(e.target.value)}
        />

        <OtpInput value={otp} onChange={setOtp} />

        <Button type="submit" size="lg" loading={verifying} className="w-full">
          Verify email
        </Button>

        <Button
          type="button"
          variant="secondary"
          loading={sending}
          disabled={cooldown > 0}
          onClick={handleSendOtp}
          className="w-full"
        >
          {cooldown > 0 ? `Resend code in ${cooldown}s` : 'Send / Resend OTP'}
        </Button>

        <p className="pt-2 text-center text-sm text-slate-600">
          <Link to="/login" className="font-medium text-indigo-600 hover:underline">
            Back to sign in
          </Link>
        </p>
      </form>
    </AuthLayout>
  );
}
