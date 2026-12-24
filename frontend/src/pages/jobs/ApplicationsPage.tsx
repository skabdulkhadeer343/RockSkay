import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Building2, ClipboardList, FileText } from 'lucide-react';
import { jobApi } from '../../api/job';
import { useToast } from '../../context/ToastContext';
import { toApiError } from '../../lib/apiClient';
import { formatRelativeTime } from '../../lib/utils';
import { Card, EmptyState, Pagination, Spinner } from '../../components/ui/Feedback';
import { Button } from '../../components/ui/Button';
import { StatusBadge } from '../../components/ui/Badge';

export function ApplicationsPage() {
  const [page, setPage] = useState(0);
  const queryClient = useQueryClient();
  const { showToast } = useToast();

  const appsQuery = useQuery({
    queryKey: ['my-applications', page],
    queryFn: () => jobApi.getMyApplications({ page, size: 10 }),
  });

  const withdrawMutation = useMutation({
    mutationFn: jobApi.withdrawApplication,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['my-applications'] });
      showToast('Application withdrawn.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-slate-900">My Applications</h1>
        <p className="mt-1 text-sm text-slate-500">
          Track the status of every job you&apos;ve applied to on RockSkay.
        </p>
      </div>

      {appsQuery.isLoading ? (
        <Spinner label="Loading applications..." />
      ) : appsQuery.data?.data.length === 0 ? (
        <Card>
          <EmptyState
            icon={<ClipboardList className="h-6 w-6" />}
            title="No applications yet"
            description="Browse open roles and submit your first application."
            action={
              <Link
                to="/jobs"
                className="inline-flex items-center rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700"
              >
                Browse Jobs
              </Link>
            }
          />
        </Card>
      ) : (
        <Card>
          <ul className="divide-y divide-slate-100">
            {appsQuery.data?.data.map((app) => (
              <li
                key={app.id}
                className="flex flex-col justify-between gap-4 p-5 sm:flex-row sm:items-center"
              >
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <p className="text-base font-semibold text-slate-900">{app.jobTitle}</p>
                    <StatusBadge status={app.status} />
                  </div>
                  <div className="flex flex-wrap items-center gap-3 text-xs text-slate-500">
                    <span className="inline-flex items-center gap-1 font-medium text-slate-700">
                      <Building2 className="h-3.5 w-3.5" /> {app.companyName}
                    </span>
                    {app.resumeFileName && (
                      <span className="inline-flex items-center gap-1">
                        <FileText className="h-3.5 w-3.5" /> {app.resumeFileName}
                      </span>
                    )}
                    <span>Applied {formatRelativeTime(app.createdAt)}</span>
                  </div>
                </div>

                {app.status !== 'WITHDRAWN' && app.status !== 'REJECTED' && (
                  <Button
                    variant="secondary"
                    size="sm"
                    loading={withdrawMutation.isPending}
                    onClick={() => withdrawMutation.mutate(app.id)}
                  >
                    Withdraw
                  </Button>
                )}
              </li>
            ))}
          </ul>
          <div className="px-5 pb-4">
            <Pagination
              page={page}
              totalPages={appsQuery.data?.totalPages ?? 0}
              onPageChange={setPage}
            />
          </div>
        </Card>
      )}
    </div>
  );
}
