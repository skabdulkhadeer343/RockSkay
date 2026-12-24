import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Building2, MapPin, Search } from 'lucide-react';
import { jobApi } from '../../api/job';
import { metadataApi, profileApi } from '../../api/profile';
import { useToast } from '../../context/ToastContext';
import { toApiError } from '../../lib/apiClient';
import { formatEnumLabel, formatRelativeTime, formatSalaryRange } from '../../lib/utils';
import type { JobResponse, JobType, WorkMode } from '../../types/api';
import { Card, EmptyState, ErrorBanner, Pagination, Spinner } from '../../components/ui/Feedback';
import { Button } from '../../components/ui/Button';
import { Badge, StatusBadge } from '../../components/ui/Badge';
import { Select, Textarea } from '../../components/ui/FormField';
import { Modal } from '../../components/ui/Modal';

export function JobsPage() {
  const [queryInput, setQueryInput] = useState('');
  const [appliedQuery, setAppliedQuery] = useState('');
  const [jobType, setJobType] = useState<JobType | ''>('');
  const [workMode, setWorkMode] = useState<WorkMode | ''>('');
  const [locationId, setLocationId] = useState<string>('');
  const [roleId, setRoleId] = useState<string>('');
  const [page, setPage] = useState(0);

  const [selectedJob, setSelectedJob] = useState<JobResponse | null>(null);
  const [applyResumeId, setApplyResumeId] = useState('');
  const [coverLetter, setCoverLetter] = useState('');

  const queryClient = useQueryClient();
  const { showToast } = useToast();

  const jobsQuery = useQuery({
    queryKey: ['jobs', appliedQuery, jobType, workMode, locationId, roleId, page],
    queryFn: () =>
      jobApi.search({
        q: appliedQuery || undefined,
        jobType: jobType || undefined,
        workMode: workMode || undefined,
        locationId: locationId ? Number(locationId) : undefined,
        roleId: roleId ? Number(roleId) : undefined,
        page,
        size: 10,
      }),
  });

  const locationsQuery = useQuery({
    queryKey: ['meta-locations'],
    queryFn: () => metadataApi.searchLocations(),
  });
  const rolesQuery = useQuery({
    queryKey: ['meta-roles'],
    queryFn: () => metadataApi.searchJobRoles(),
  });
  const resumesQuery = useQuery({
    queryKey: ['profile-resumes'],
    queryFn: profileApi.getResumes,
  });

  const applyMutation = useMutation({
    mutationFn: () =>
      jobApi.apply(selectedJob!.id, {
        resumeId: applyResumeId || undefined,
        coverLetter: coverLetter.trim() || undefined,
      }),
    onSuccess: () => {
      setSelectedJob(null);
      setCoverLetter('');
      queryClient.invalidateQueries({ queryKey: ['my-applications'] });
      showToast('Application submitted!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const handleSearch = (e: FormEvent) => {
    e.preventDefault();
    setPage(0);
    setAppliedQuery(queryInput);
  };

  const openApplyModal = (job: JobResponse) => {
    const primary = resumesQuery.data?.find((r) => r.isPrimary);
    setApplyResumeId(primary?.id ?? resumesQuery.data?.[0]?.id ?? '');
    setCoverLetter('');
    setSelectedJob(job);
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-slate-900">Find your next role</h1>
        <p className="mt-1 text-sm text-slate-500">
          Search verified openings and apply directly with your saved PDF resume.
        </p>
      </div>

      <Card className="p-4">
        <search>
          <form onSubmit={handleSearch} className="grid grid-cols-1 gap-3 md:grid-cols-12 md:items-end">
            <div className="md:col-span-4">
              <label htmlFor="job-search" className="mb-1 block text-xs font-medium text-slate-600">
                Keyword
              </label>
              <div className="relative">
                <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  id="job-search"
                  type="search"
                  placeholder="Title, skill, or description..."
                  value={queryInput}
                  onChange={(e) => setQueryInput(e.target.value)}
                  className="min-h-[42px] w-full rounded-lg border border-slate-300 bg-white pr-3 pl-9 text-sm focus:border-indigo-500 focus:outline-2 focus:outline-indigo-500/20"
                />
              </div>
            </div>

            <div className="md:col-span-2">
              <Select
                label="Job type"
                value={jobType}
                onChange={(e) => {
                  setJobType(e.target.value as JobType | '');
                  setPage(0);
                }}
              >
                <option value="">All types</option>
                <option value="FULL_TIME">Full Time</option>
                <option value="PART_TIME">Part Time</option>
                <option value="CONTRACT">Contract</option>
                <option value="INTERNSHIP">Internship</option>
                <option value="FREELANCE">Freelance</option>
              </Select>
            </div>

            <div className="md:col-span-2">
              <Select
                label="Work mode"
                value={workMode}
                onChange={(e) => {
                  setWorkMode(e.target.value as WorkMode | '');
                  setPage(0);
                }}
              >
                <option value="">All modes</option>
                <option value="REMOTE">Remote</option>
                <option value="HYBRID">Hybrid</option>
                <option value="ONSITE">Onsite</option>
              </Select>
            </div>

            <div className="md:col-span-2">
              <Select
                label="Location"
                value={locationId}
                onChange={(e) => {
                  setLocationId(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">All locations</option>
                {locationsQuery.data?.map((l) => (
                  <option key={l.id} value={l.id}>
                    {l.displayName}
                  </option>
                ))}
              </Select>
            </div>

            <div className="md:col-span-2">
              <Button type="submit" className="w-full">
                Search
              </Button>
            </div>
          </form>
        </search>

        <div className="mt-3 flex flex-wrap items-center gap-2">
          <label htmlFor="role-filter" className="text-xs font-medium text-slate-500">
            Role:
          </label>
          <select
            id="role-filter"
            value={roleId}
            onChange={(e) => {
              setRoleId(e.target.value);
              setPage(0);
            }}
            className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1 text-xs text-slate-700"
          >
            <option value="">Any role</option>
            {rolesQuery.data?.map((r) => (
              <option key={r.id} value={r.id}>
                {r.name}
              </option>
            ))}
          </select>
        </div>
      </Card>

      {jobsQuery.isLoading ? (
        <Spinner label="Loading jobs..." />
      ) : jobsQuery.isError ? (
        <ErrorBanner message={toApiError(jobsQuery.error).message} />
      ) : jobsQuery.data?.data.length === 0 ? (
        <Card>
          <EmptyState
            icon={
              <img
                src="/assets/icon-rocket.jpg"
                alt=""
                className="h-12 w-12 object-contain mix-blend-multiply"
              />
            }
            title="No matching jobs found"
            description="Try adjusting your search keywords or clearing filters."
          />
        </Card>
      ) : (
        <div className="space-y-4">
          {jobsQuery.data?.data.map((job) => {
            const salary = formatSalaryRange(job.salaryMin, job.salaryMax, job.salaryCurrency);
            return (
              <Card key={job.id} className="p-5 transition-colors hover:border-indigo-200">
                <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
                  <div className="space-y-2">
                    <div className="flex flex-wrap items-center gap-2">
                      <h2 className="text-lg font-semibold text-slate-900">{job.title}</h2>
                      <StatusBadge status={job.workMode} />
                      <Badge>{formatEnumLabel(job.jobType)}</Badge>
                    </div>
                    <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-slate-500">
                      <span className="inline-flex items-center gap-1 font-medium text-slate-700">
                        <Building2 className="h-3.5 w-3.5" /> {job.companyName}
                      </span>
                      {job.location && (
                        <span className="inline-flex items-center gap-1">
                          <MapPin className="h-3.5 w-3.5" /> {job.location.displayName}
                        </span>
                      )}
                      {salary && <span className="font-medium text-emerald-700">{salary}</span>}
                      <span>Posted {formatRelativeTime(job.createdAt)}</span>
                    </div>
                    <p className="line-clamp-2 text-sm text-slate-600">{job.description}</p>
                    {job.skills.length > 0 && (
                      <div className="flex flex-wrap gap-1.5 pt-1">
                        {job.skills.map((s) => (
                          <Badge key={s.id} tone="indigo">
                            {s.name}
                          </Badge>
                        ))}
                      </div>
                    )}
                  </div>
                  <Button onClick={() => openApplyModal(job)} className="shrink-0">
                    View &amp; Apply
                  </Button>
                </div>
              </Card>
            );
          })}

          <Pagination
            page={page}
            totalPages={jobsQuery.data?.totalPages ?? 0}
            onPageChange={setPage}
          />
        </div>
      )}

      {/* Job Detail & Apply Modal */}
      <Modal
        open={Boolean(selectedJob)}
        onClose={() => setSelectedJob(null)}
        title={selectedJob?.title ?? 'Job details'}
        maxWidthClass="max-w-2xl"
      >
        {selectedJob && (
          <div className="space-y-4">
            <div className="flex flex-wrap items-center gap-2 text-sm text-slate-600">
              <span className="font-semibold text-slate-900">{selectedJob.companyName}</span>
              <span>·</span>
              <StatusBadge status={selectedJob.workMode} />
              <Badge>{formatEnumLabel(selectedJob.jobType)}</Badge>
              {selectedJob.location && <span>· {selectedJob.location.displayName}</span>}
            </div>

            {formatSalaryRange(selectedJob.salaryMin, selectedJob.salaryMax, selectedJob.salaryCurrency) && (
              <p className="text-sm font-semibold text-emerald-700">
                {formatSalaryRange(selectedJob.salaryMin, selectedJob.salaryMax, selectedJob.salaryCurrency)}
              </p>
            )}

            <p className="whitespace-pre-wrap text-sm leading-relaxed text-slate-700">
              {selectedJob.description}
            </p>

            <form
              onSubmit={(e: FormEvent) => {
                e.preventDefault();
                applyMutation.mutate();
              }}
              className="space-y-3 border-t border-slate-100 pt-4"
            >
              <Select
                label="Attach resume (optional)"
                value={applyResumeId}
                onChange={(e) => setApplyResumeId(e.target.value)}
              >
                <option value="">No resume attached</option>
                {resumesQuery.data?.map((r) => (
                  <option key={r.id} value={r.id}>
                    {r.fileName} {r.isPrimary ? '(Primary)' : ''}
                  </option>
                ))}
              </Select>
              <Textarea
                label="Cover letter (optional)"
                placeholder="Briefly explain why you're a great fit..."
                value={coverLetter}
                onChange={(e) => setCoverLetter(e.target.value)}
              />
              <div className="flex justify-end gap-2 pt-2">
                <Button variant="secondary" onClick={() => setSelectedJob(null)}>
                  Cancel
                </Button>
                <Button type="submit" loading={applyMutation.isPending}>
                  Submit application
                </Button>
              </div>
            </form>
          </div>
        )}
      </Modal>
    </div>
  );
}
