import { useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  ArrowLeft,
  Check,
  Download,
  Globe,
  Plus,
  ShieldAlert,
  Trash2,
  UserPlus,
  X,
} from 'lucide-react';
import { companyApi } from '../../api/company';
import { jobApi } from '../../api/job';
import { metadataApi, profileApi } from '../../api/profile';
import { useToast } from '../../context/ToastContext';
import { ApiClientError, toApiError } from '../../lib/apiClient';
import { formatEnumLabel, formatRelativeTime } from '../../lib/utils';
import type {
  CompanyMemberRole,
  JobApplicationResponse,
  JobApplicationStatus,
  JobStatus,
  JobType,
  WorkMode,
} from '../../types/api';
import { Card, ErrorBanner, Spinner } from '../../components/ui/Feedback';
import { Button } from '../../components/ui/Button';
import { Badge, StatusBadge } from '../../components/ui/Badge';
import { Input, OtpInput, Select, Textarea } from '../../components/ui/FormField';
import { Modal } from '../../components/ui/Modal';

type Tab = 'jobs' | 'team';
const PIPELINE_STATUSES: JobApplicationStatus[] = [
  'APPLIED',
  'REVIEWING',
  'SHORTLISTED',
  'INTERVIEW',
  'OFFERED',
  'REJECTED',
];

export function CompanyWorkspacePage() {
  const { companyId = '' } = useParams();
  const [tab, setTab] = useState<Tab>('jobs');
  const [createJobOpen, setCreateJobOpen] = useState(false);
  const [inviteOpen, setInviteOpen] = useState(false);
  const [activeJobId, setActiveJobId] = useState<string | null>(null);

  // OTP-protected recruiter resume download modal state
  const [resumeTarget, setResumeTarget] = useState<JobApplicationResponse | null>(null);
  const [otpSent, setOtpSent] = useState(false);
  const [otp, setOtp] = useState('');
  const [otpError, setOtpError] = useState<ApiClientError | null>(null);
  const [otpLoading, setOtpLoading] = useState(false);

  const [inviteEmail, setInviteEmail] = useState('');
  const [inviteRole, setInviteRole] = useState<CompanyMemberRole>('RECRUITER');

  const [jobForm, setJobForm] = useState({
    title: '',
    description: '',
    jobType: 'FULL_TIME' as JobType,
    workMode: 'REMOTE' as WorkMode,
    roleId: '',
    locationId: '',
    salaryMin: '',
    salaryMax: '',
    salaryCurrency: 'USD',
    skillIds: [] as number[],
  });

  const queryClient = useQueryClient();
  const { showToast } = useToast();

  const companyQuery = useQuery({
    queryKey: ['company', companyId],
    queryFn: () => companyApi.getById(companyId),
    enabled: Boolean(companyId),
  });

  const mineQuery = useQuery({ queryKey: ['companies-mine'], queryFn: companyApi.getMine });
  const isMember = Boolean(mineQuery.data?.some((c) => c.id === companyId));

  const membersQuery = useQuery({
    queryKey: ['company-members', companyId],
    queryFn: () => companyApi.getMembers(companyId),
    enabled: Boolean(companyId) && isMember,
  });

  const jobsQuery = useQuery({
    queryKey: ['company-jobs', companyId],
    queryFn: () => jobApi.search({ companyId, size: 50 }),
    enabled: Boolean(companyId),
  });

  const applicationsQuery = useQuery({
    queryKey: ['job-applications', activeJobId],
    queryFn: () => jobApi.getJobApplications(activeJobId!, { size: 50 }),
    enabled: Boolean(activeJobId) && isMember,
  });

  const rolesQuery = useQuery({ queryKey: ['meta-roles'], queryFn: () => metadataApi.searchJobRoles() });
  const locationsQuery = useQuery({ queryKey: ['meta-locations'], queryFn: () => metadataApi.searchLocations() });
  const skillsQuery = useQuery({ queryKey: ['meta-skills'], queryFn: () => metadataApi.searchSkills() });

  const createJobMutation = useMutation({
    mutationFn: () =>
      jobApi.create({
        companyId,
        title: jobForm.title,
        description: jobForm.description,
        jobType: jobForm.jobType,
        workMode: jobForm.workMode,
        roleId: jobForm.roleId ? Number(jobForm.roleId) : undefined,
        locationId: jobForm.locationId ? Number(jobForm.locationId) : undefined,
        salaryMin: jobForm.salaryMin ? Number(jobForm.salaryMin) : undefined,
        salaryMax: jobForm.salaryMax ? Number(jobForm.salaryMax) : undefined,
        salaryCurrency: jobForm.salaryCurrency || 'USD',
        skillIds: jobForm.skillIds,
        status: 'OPEN',
      }),
    onSuccess: () => {
      setCreateJobOpen(false);
      setJobForm({
        title: '',
        description: '',
        jobType: 'FULL_TIME',
        workMode: 'REMOTE',
        roleId: '',
        locationId: '',
        salaryMin: '',
        salaryMax: '',
        salaryCurrency: 'USD',
        skillIds: [],
      });
      queryClient.invalidateQueries({ queryKey: ['company-jobs', companyId] });
      queryClient.invalidateQueries({ queryKey: ['jobs'] });
      showToast('Job published!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const statusMutation = useMutation({
    mutationFn: ({ jobId, status }: { jobId: string; status: JobStatus }) =>
      jobApi.updateStatus(jobId, status),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['company-jobs', companyId] });
      showToast('Job status updated.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const appStatusMutation = useMutation({
    mutationFn: ({ jobId, appId, status }: { jobId: string; appId: string; status: JobApplicationStatus }) =>
      jobApi.updateApplicationStatus(jobId, appId, status),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['job-applications', activeJobId] });
      showToast('Applicant status updated.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const inviteMutation = useMutation({
    mutationFn: () => companyApi.inviteMember(companyId, inviteEmail, inviteRole),
    onSuccess: () => {
      setInviteOpen(false);
      setInviteEmail('');
      queryClient.invalidateQueries({ queryKey: ['company-members', companyId] });
      showToast('Member added to company!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const approveMutation = useMutation({
    mutationFn: (memberId: string) => companyApi.approveMember(companyId, memberId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['company-members', companyId] });
      showToast('Member approved.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const rejectMutation = useMutation({
    mutationFn: (memberId: string) => companyApi.rejectMember(companyId, memberId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['company-members', companyId] });
      showToast('Member rejected.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const removeMemberMutation = useMutation({
    mutationFn: (memberId: string) => companyApi.removeMember(companyId, memberId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['company-members', companyId] });
      showToast('Member removed.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const handleSendResumeOtp = async () => {
    if (!resumeTarget?.resumeId) return;
    setOtpError(null);
    setOtpLoading(true);
    try {
      await profileApi.sendResumeDownloadOtp(resumeTarget.resumeId);
      setOtpSent(true);
      showToast('OTP sent to your email for secure resume download.', 'info');
    } catch (err) {
      setOtpError(toApiError(err));
    } finally {
      setOtpLoading(false);
    }
  };

  const handleVerifyAndDownload = async (e: FormEvent) => {
    e.preventDefault();
    if (!resumeTarget?.resumeId) return;
    setOtpError(null);
    setOtpLoading(true);
    try {
      const tokenRes = await profileApi.verifyResumeDownloadOtp(resumeTarget.resumeId, otp);
      const blob = await profileApi.downloadResumeBlob(resumeTarget.resumeId, tokenRes.downloadToken);
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = resumeTarget.resumeFileName || 'resume.pdf';
      a.click();
      URL.revokeObjectURL(url);
      showToast('Resume downloaded (audit event recorded).');
      setResumeTarget(null);
      setOtp('');
      setOtpSent(false);
    } catch (err) {
      setOtpError(toApiError(err));
    } finally {
      setOtpLoading(false);
    }
  };

  if (companyQuery.isLoading) return <Spinner label="Loading company..." />;
  const company = companyQuery.data;
  if (!company) return <ErrorBanner message="Company not found." />;

  return (
    <div className="space-y-6">
      <Link to="/companies" className="inline-flex items-center gap-1 text-sm text-slate-500 hover:text-slate-900">
        <ArrowLeft className="h-4 w-4" /> Back to companies
      </Link>

      <Card className="p-6">
        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="text-2xl font-semibold text-slate-900">{company.name}</h1>
              {isMember && <Badge tone="indigo">Active Member</Badge>}
            </div>
            <div className="mt-1 flex flex-wrap items-center gap-3 text-xs text-slate-500">
              {company.industry && <span>{company.industry}</span>}
              {company.website && (
                <a
                  href={company.website}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1 text-indigo-600 hover:underline"
                >
                  <Globe className="h-3.5 w-3.5" /> {company.website}
                </a>
              )}
            </div>
            {company.description && <p className="mt-3 text-sm text-slate-700">{company.description}</p>}
          </div>
          {isMember && (
            <div className="flex shrink-0 gap-2">
              <Button variant="secondary" onClick={() => setInviteOpen(true)}>
                <UserPlus className="h-4 w-4" /> Invite
              </Button>
              <Button onClick={() => setCreateJobOpen(true)}>
                <Plus className="h-4 w-4" /> Post job
              </Button>
            </div>
          )}
        </div>
      </Card>

      {isMember && (
        <div role="tablist" className="flex gap-2 border-b border-slate-200">
          <button
            role="tab"
            type="button"
            aria-selected={tab === 'jobs'}
            onClick={() => setTab('jobs')}
            className={`cursor-pointer border-b-2 px-4 py-2.5 text-sm font-medium ${
              tab === 'jobs' ? 'border-indigo-600 text-indigo-600' : 'border-transparent text-slate-500'
            }`}
          >
            Jobs ({jobsQuery.data?.totalElements ?? 0})
          </button>
          <button
            role="tab"
            type="button"
            aria-selected={tab === 'team'}
            onClick={() => setTab('team')}
            className={`cursor-pointer border-b-2 px-4 py-2.5 text-sm font-medium ${
              tab === 'team' ? 'border-indigo-600 text-indigo-600' : 'border-transparent text-slate-500'
            }`}
          >
            Team &amp; Requests ({membersQuery.data?.length ?? 0})
          </button>
        </div>
      )}

      {tab === 'jobs' && (
        <Card>
          {jobsQuery.isLoading ? (
            <Spinner />
          ) : jobsQuery.data?.data.length === 0 ? (
            <p className="p-6 text-sm text-slate-500">No open jobs listed yet.</p>
          ) : (
            <ul className="divide-y divide-slate-100">
              {jobsQuery.data?.data.map((job) => (
                <li
                  key={job.id}
                  className="flex flex-col justify-between gap-3 p-5 sm:flex-row sm:items-center"
                >
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <h3 className="text-base font-semibold text-slate-900">{job.title}</h3>
                      <StatusBadge status={job.status} />
                      <StatusBadge status={job.workMode} />
                    </div>
                    <p className="mt-1 text-xs text-slate-500">
                      {formatEnumLabel(job.jobType)}
                      {job.location && ` · ${job.location.displayName}`} · Posted{' '}
                      {formatRelativeTime(job.createdAt)}
                    </p>
                  </div>
                  {isMember && (
                    <div className="flex flex-wrap items-center gap-2">
                      <Button
                        variant="secondary"
                        size="sm"
                        onClick={() => setActiveJobId(job.id)}
                      >
                        View applicants
                      </Button>
                      <Button
                        variant="ghost"
                        size="sm"
                        onClick={() =>
                          statusMutation.mutate({
                            jobId: job.id,
                            status: job.status === 'OPEN' ? 'CLOSED' : 'OPEN',
                          })
                        }
                      >
                        {job.status === 'OPEN' ? 'Close' : 'Reopen'}
                      </Button>
                    </div>
                  )}
                </li>
              ))}
            </ul>
          )}
        </Card>
      )}

      {tab === 'team' && isMember && (
        <Card>
          {membersQuery.isLoading ? (
            <Spinner />
          ) : (
            <ul className="divide-y divide-slate-100">
              {membersQuery.data?.map((m) => (
                <li
                  key={m.id}
                  className="flex flex-col justify-between gap-3 p-4 sm:flex-row sm:items-center"
                >
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <p className="text-sm font-semibold text-slate-900">
                        {m.firstName} {m.lastName}
                      </p>
                      <StatusBadge status={m.memberRole} />
                      <StatusBadge status={m.status} />
                    </div>
                    <p className="text-xs text-slate-500">{m.email}</p>
                  </div>

                  <div className="flex items-center gap-2">
                    {m.status === 'PENDING' && (
                      <>
                        <Button size="sm" onClick={() => approveMutation.mutate(m.id)}>
                          <Check className="h-3.5 w-3.5" /> Approve
                        </Button>
                        <Button variant="secondary" size="sm" onClick={() => rejectMutation.mutate(m.id)}>
                          <X className="h-3.5 w-3.5" /> Reject
                        </Button>
                      </>
                    )}
                    {m.status === 'ACTIVE' && m.memberRole !== 'OWNER' && (
                      <Button variant="ghost" size="sm" onClick={() => removeMemberMutation.mutate(m.id)}>
                        <Trash2 className="h-4 w-4 text-rose-500" />
                      </Button>
                    )}
                  </div>
                </li>
              ))}
            </ul>
          )}
        </Card>
      )}

      {/* Create Job Modal */}
      <Modal
        open={createJobOpen}
        onClose={() => setCreateJobOpen(false)}
        title="Post a new job"
        maxWidthClass="max-w-xl"
      >
        <form
          onSubmit={(e: FormEvent) => {
            e.preventDefault();
            createJobMutation.mutate();
          }}
          className="space-y-3"
        >
          <Input
            label="Job title"
            required
            value={jobForm.title}
            onChange={(e) => setJobForm({ ...jobForm, title: e.target.value })}
          />
          <Textarea
            label="Description"
            required
            rows={4}
            value={jobForm.description}
            onChange={(e) => setJobForm({ ...jobForm, description: e.target.value })}
          />
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <Select
              label="Job type"
              value={jobForm.jobType}
              onChange={(e) => setJobForm({ ...jobForm, jobType: e.target.value as JobType })}
            >
              <option value="FULL_TIME">Full Time</option>
              <option value="PART_TIME">Part Time</option>
              <option value="CONTRACT">Contract</option>
              <option value="INTERNSHIP">Internship</option>
              <option value="FREELANCE">Freelance</option>
            </Select>
            <Select
              label="Work mode"
              value={jobForm.workMode}
              onChange={(e) => setJobForm({ ...jobForm, workMode: e.target.value as WorkMode })}
            >
              <option value="REMOTE">Remote</option>
              <option value="HYBRID">Hybrid</option>
              <option value="ONSITE">Onsite</option>
            </Select>
          </div>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <Select
              label="Role"
              value={jobForm.roleId}
              onChange={(e) => setJobForm({ ...jobForm, roleId: e.target.value })}
            >
              <option value="">Optional</option>
              {rolesQuery.data?.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.name}
                </option>
              ))}
            </Select>
            <Select
              label="Location"
              value={jobForm.locationId}
              onChange={(e) => setJobForm({ ...jobForm, locationId: e.target.value })}
            >
              <option value="">Optional</option>
              {locationsQuery.data?.map((l) => (
                <option key={l.id} value={l.id}>
                  {l.displayName}
                </option>
              ))}
            </Select>
          </div>
          <div className="grid grid-cols-3 gap-3">
            <Input
              label="Min salary"
              type="number"
              min={0}
              value={jobForm.salaryMin}
              onChange={(e) => setJobForm({ ...jobForm, salaryMin: e.target.value })}
            />
            <Input
              label="Max salary"
              type="number"
              min={0}
              value={jobForm.salaryMax}
              onChange={(e) => setJobForm({ ...jobForm, salaryMax: e.target.value })}
            />
            <Input
              label="Currency"
              value={jobForm.salaryCurrency}
              onChange={(e) => setJobForm({ ...jobForm, salaryCurrency: e.target.value.toUpperCase() })}
            />
          </div>
          <div>
            <p className="mb-1 text-sm font-medium text-slate-700">Required skills</p>
            <div className="flex max-h-28 flex-wrap gap-1.5 overflow-y-auto">
              {skillsQuery.data?.map((s) => {
                const selected = jobForm.skillIds.includes(s.id);
                return (
                  <button
                    key={s.id}
                    type="button"
                    onClick={() =>
                      setJobForm({
                        ...jobForm,
                        skillIds: selected
                          ? jobForm.skillIds.filter((id) => id !== s.id)
                          : [...jobForm.skillIds, s.id],
                      })
                    }
                    className={`cursor-pointer rounded-full border px-2.5 py-0.5 text-xs ${
                      selected
                        ? 'border-indigo-600 bg-indigo-600 text-white'
                        : 'border-slate-300 text-slate-600'
                    }`}
                  >
                    {s.name}
                  </button>
                );
              })}
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" onClick={() => setCreateJobOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={createJobMutation.isPending}>
              Publish job
            </Button>
          </div>
        </form>
      </Modal>

      {/* Invite Member Modal */}
      <Modal open={inviteOpen} onClose={() => setInviteOpen(false)} title="Invite recruiter">
        <form
          onSubmit={(e: FormEvent) => {
            e.preventDefault();
            inviteMutation.mutate();
          }}
          className="space-y-4"
        >
          <Input
            label="Recruiter email"
            type="email"
            required
            value={inviteEmail}
            onChange={(e) => setInviteEmail(e.target.value)}
          />
          <Select
            label="Role"
            value={inviteRole}
            onChange={(e) => setInviteRole(e.target.value as CompanyMemberRole)}
          >
            <option value="RECRUITER">Recruiter</option>
            <option value="ADMIN">Admin</option>
          </Select>
          <div className="flex justify-end gap-2">
            <Button variant="secondary" onClick={() => setInviteOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={inviteMutation.isPending}>
              Add member
            </Button>
          </div>
        </form>
      </Modal>

      {/* Applicants Pipeline Modal */}
      <Modal
        open={Boolean(activeJobId)}
        onClose={() => setActiveJobId(null)}
        title="Applicants pipeline"
        maxWidthClass="max-w-2xl"
      >
        {applicationsQuery.isLoading ? (
          <Spinner label="Loading applicants..." />
        ) : applicationsQuery.data?.data.length === 0 ? (
          <p className="py-4 text-sm text-slate-500">No applications submitted for this job yet.</p>
        ) : (
          <ul className="divide-y divide-slate-100">
            {applicationsQuery.data?.data.map((app) => (
              <li key={app.id} className="space-y-2 py-4 first:pt-0 last:pb-0">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <p className="text-sm font-semibold text-slate-900">
                      {app.applicantFirstName} {app.applicantLastName}
                    </p>
                    <p className="text-xs text-slate-500">
                      {app.applicantEmail} · Applied {formatRelativeTime(app.createdAt)}
                    </p>
                  </div>
                  <StatusBadge status={app.status} />
                </div>

                {app.coverLetter && (
                  <p className="rounded-lg bg-slate-50 p-2.5 text-xs text-slate-700">{app.coverLetter}</p>
                )}

                <div className="flex flex-wrap items-center gap-2">
                  {app.status !== 'WITHDRAWN' && (
                    <select
                      aria-label="Update application status"
                      value={app.status}
                      onChange={(e) =>
                        appStatusMutation.mutate({
                          jobId: app.jobId,
                          appId: app.id,
                          status: e.target.value as JobApplicationStatus,
                        })
                      }
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-700"
                    >
                      {PIPELINE_STATUSES.map((s) => (
                        <option key={s} value={s}>
                          {formatEnumLabel(s)}
                        </option>
                      ))}
                    </select>
                  )}

                  {app.resumeId && (
                    <Button
                      variant="secondary"
                      size="sm"
                      onClick={() => {
                        setResumeTarget(app);
                        setOtpSent(false);
                        setOtp('');
                        setOtpError(null);
                      }}
                    >
                      <Download className="h-3.5 w-3.5" /> Secure Resume ({app.resumeFileName})
                    </Button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </Modal>

      {/* OTP-Protected Resume Download Modal */}
      <Modal
        open={Boolean(resumeTarget)}
        onClose={() => setResumeTarget(null)}
        title="Verify identity to download resume"
      >
        <div className="space-y-4">
          <div className="flex items-start gap-2.5 rounded-lg border border-indigo-200 bg-indigo-50 p-3 text-xs text-indigo-800">
            <ShieldAlert className="mt-0.5 h-4 w-4 shrink-0 text-indigo-600" />
            <p>
              To protect candidate privacy, downloading{' '}
              <span className="font-semibold">{resumeTarget?.resumeFileName}</span> requires email
              OTP verification. A single-use 60-second download token is issued and recorded in the
              candidate&apos;s audit log.
            </p>
          </div>

          {otpError && <ErrorBanner message={otpError.message} errors={otpError.errors} />}

          {!otpSent ? (
            <Button onClick={handleSendResumeOtp} loading={otpLoading} className="w-full">
              Send OTP to my email
            </Button>
          ) : (
            <form onSubmit={handleVerifyAndDownload} className="space-y-4">
              <OtpInput value={otp} onChange={setOtp} />
              <Button type="submit" loading={otpLoading} className="w-full">
                Verify &amp; Download PDF
              </Button>
            </form>
          )}
        </div>
      </Modal>
    </div>
  );
}
