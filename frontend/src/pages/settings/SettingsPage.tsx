import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Shield, Trash2 } from 'lucide-react';
import { authApi } from '../../api/auth';
import { profileApi } from '../../api/profile';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { ApiClientError, toApiError } from '../../lib/apiClient';
import { formatEnumLabel } from '../../lib/utils';
import type { ProfileSection, ProfileVisibility } from '../../types/api';
import { Card, ErrorBanner, Spinner } from '../../components/ui/Feedback';
import { Button } from '../../components/ui/Button';
import { OtpInput } from '../../components/ui/FormField';
import { Modal } from '../../components/ui/Modal';

const VISIBILITY_OPTIONS: ProfileVisibility[] = ['PUBLIC', 'CONNECTIONS_ONLY', 'PRIVATE'];

export function SettingsPage() {
  const queryClient = useQueryClient();
  const { clearSession } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [deleteModalOpen, setDeleteModalOpen] = useState(false);
  const [deleteOtpSent, setDeleteOtpSent] = useState(false);
  const [deleteOtp, setDeleteOtp] = useState('');
  const [deleteError, setDeleteError] = useState<ApiClientError | null>(null);
  const [deleteLoading, setDeleteLoading] = useState(false);

  const privacyQuery = useQuery({
    queryKey: ['profile-privacy'],
    queryFn: profileApi.getPrivacy,
  });

  const updatePrivacyMutation = useMutation({
    mutationFn: (payload: { section: ProfileSection; visibility: ProfileVisibility }) =>
      profileApi.updatePrivacy([payload]),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['profile-privacy'] });
      showToast('Visibility updated.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const handleSendDeleteOtp = async () => {
    setDeleteError(null);
    setDeleteLoading(true);
    try {
      await authApi.sendAccountDeleteOtp();
      setDeleteOtpSent(true);
      showToast('Account deletion OTP sent to your email.', 'info');
    } catch (err) {
      setDeleteError(toApiError(err));
    } finally {
      setDeleteLoading(false);
    }
  };

  const handleConfirmDelete = async (e: FormEvent) => {
    e.preventDefault();
    setDeleteError(null);
    setDeleteLoading(true);
    try {
      await authApi.verifyAccountDelete(deleteOtp);
      clearSession();
      showToast('Your account has been deleted.');
      navigate('/login');
    } catch (err) {
      setDeleteError(toApiError(err));
    } finally {
      setDeleteLoading(false);
    }
  };

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-slate-900">Privacy &amp; Settings</h1>
        <p className="mt-1 text-sm text-slate-500">
          Control who can view each section of your profile and manage account security.
        </p>
      </div>

      <Card className="p-6">
        <div className="mb-4 flex items-center gap-2">
          <Shield className="h-5 w-5 text-indigo-600" />
          <h2 className="text-lg font-semibold text-slate-900">Section visibility</h2>
        </div>

        {privacyQuery.isLoading ? (
          <Spinner label="Loading privacy settings..." />
        ) : (
          <ul className="divide-y divide-slate-100">
            {privacyQuery.data?.settings.map((setting) => (
              <li
                key={setting.section}
                className="flex flex-wrap items-center justify-between gap-3 py-3 first:pt-0 last:pb-0"
              >
                <span className="text-sm font-medium text-slate-800">
                  {formatEnumLabel(setting.section)}
                </span>
                <select
                  aria-label={`${formatEnumLabel(setting.section)} visibility`}
                  value={setting.visibility}
                  onChange={(e) =>
                    updatePrivacyMutation.mutate({
                      section: setting.section,
                      visibility: e.target.value as ProfileVisibility,
                    })
                  }
                  className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700"
                >
                  {VISIBILITY_OPTIONS.map((opt) => (
                    <option key={opt} value={opt}>
                      {formatEnumLabel(opt)}
                    </option>
                  ))}
                </select>
              </li>
            ))}
          </ul>
        )}
      </Card>

      <Card className="border-rose-200 p-6">
        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <h2 className="flex items-center gap-2 text-lg font-semibold text-rose-700">
              <Trash2 className="h-5 w-5" /> Danger zone
            </h2>
            <p className="mt-1 text-sm text-slate-600">
              Soft-delete your RockSkay account and revoke all active sessions. Requires OTP verification.
            </p>
          </div>
          <Button
            variant="danger"
            onClick={() => {
              setDeleteModalOpen(true);
              setDeleteOtpSent(false);
              setDeleteOtp('');
              setDeleteError(null);
            }}
          >
            Delete account
          </Button>
        </div>
      </Card>

      <Modal
        open={deleteModalOpen}
        onClose={() => setDeleteModalOpen(false)}
        title="Confirm account deletion"
      >
        <div className="space-y-4">
          <p className="text-sm text-slate-600">
            This will deactivate your account, hide your profile, and revoke all active login tokens.
          </p>
          {deleteError && <ErrorBanner message={deleteError.message} errors={deleteError.errors} />}
          {!deleteOtpSent ? (
            <div className="flex justify-end gap-2">
              <Button variant="secondary" autoFocus onClick={() => setDeleteModalOpen(false)}>
                Cancel
              </Button>
              <Button variant="danger" loading={deleteLoading} onClick={handleSendDeleteOtp}>
                Send confirmation OTP
              </Button>
            </div>
          ) : (
            <form onSubmit={handleConfirmDelete} className="space-y-4">
              <OtpInput value={deleteOtp} onChange={setDeleteOtp} />
              <div className="flex justify-end gap-2">
                <Button variant="secondary" onClick={() => setDeleteModalOpen(false)}>
                  Cancel
                </Button>
                <Button type="submit" variant="danger" loading={deleteLoading}>
                  Permanently delete
                </Button>
              </div>
            </form>
          )}
        </div>
      </Modal>
    </div>
  );
}
