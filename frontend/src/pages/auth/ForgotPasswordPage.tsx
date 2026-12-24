import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authApi } from '../../api/auth';
import { ApiClientError, toApiError } from '../../lib/apiClient';
import { AuthLayout } from '../../components/layout/AuthLayout';
import { Button } from '../../components/ui/Button';
import { Input, OtpInput, PasswordInput } from '../../components/ui/FormField';
import { ErrorBanner } from '../../components/ui/Feedback';
import { useToast } from '../../context/ToastContext';

export function ForgotPasswordPage() {
  const [step, setStep] = useState<'send' | 'verify'>('send');
  const [email, setEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [error, setError] = useState<ApiClientError | null>(null);
  const [loading, setLoading] = useState(false);

  const navigate = useNavigate();
  const { showToast } = useToast();

  const handleSend = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      await authApi.sendPasswordResetOtp(email);
      setStep('verify');
      showToast('Password reset OTP sent to your email.');
    } catch (err) {
      setError(toApiError(err));
    } finally {
      setLoading(false);
    }
  };

  const handleReset = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      await authApi.verifyPasswordReset(email, otp, newPassword);
      showToast('Password updated! Please sign in with your new password.');
      navigate('/login');
    } catch (err) {
      setError(toApiError(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout
      title={step === 'send' ? 'Reset your password' : 'Set a new password'}
      subtitle={
        step === 'send'
          ? 'We will email you a 6-digit verification code'
          : `Enter the code sent to ${email}`
      }
    >
      {step === 'send' ? (
        <form onSubmit={handleSend} className="space-y-4">
          {error && <ErrorBanner message={error.message} errors={error.errors} />}
          <Input
            label="Email address"
            type="email"
            autoComplete="username"
            spellCheck={false}
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
          <Button type="submit" size="lg" loading={loading} className="w-full">
            Send reset code
          </Button>
          <p className="pt-2 text-center text-sm text-slate-600">
            <Link to="/login" className="font-medium text-indigo-600 hover:underline">
              Back to sign in
            </Link>
          </p>
        </form>
      ) : (
        <form onSubmit={handleReset} className="space-y-4">
          {error && <ErrorBanner message={error.message} errors={error.errors} />}
          <OtpInput value={otp} onChange={setOtp} />
          <PasswordInput
            label="New password"
            autoComplete="new-password"
            minLength={8}
            hint="At least 8 characters."
            required
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
          />
          <Button type="submit" size="lg" loading={loading} className="w-full">
            Reset password
          </Button>
          <Button type="button" variant="ghost" onClick={() => setStep('send')} className="w-full">
            Change email
          </Button>
        </form>
      )}
    </AuthLayout>
  );
}
