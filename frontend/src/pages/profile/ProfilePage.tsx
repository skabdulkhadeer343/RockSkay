import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Briefcase,
  Download,
  FileText,
  GraduationCap,
  History,
  Plus,
  Sparkles,
  Star,
  Trash2,
  Upload,
} from 'lucide-react';
import { metadataApi, profileApi } from '../../api/profile';
import { useToast } from '../../context/ToastContext';
import { toApiError } from '../../lib/apiClient';
import { formatDate, formatEnumLabel, formatFileSize } from '../../lib/utils';
import type { JobType, ParsedResumeResponse, WorkMode } from '../../types/api';
import { Avatar, Card, EmptyState, Spinner } from '../../components/ui/Feedback';
import { Button } from '../../components/ui/Button';
import { Badge, StatusBadge } from '../../components/ui/Badge';
import { Input, Select, Textarea } from '../../components/ui/FormField';
import { Modal } from '../../components/ui/Modal';

const JOB_TYPES: JobType[] = ['FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERNSHIP', 'FREELANCE'];
const WORK_MODES: WorkMode[] = ['REMOTE', 'HYBRID', 'ONSITE'];

export function ProfilePage() {
  const queryClient = useQueryClient();
  const { showToast } = useToast();

  const [editProfileOpen, setEditProfileOpen] = useState(false);
  const [addExpOpen, setAddExpOpen] = useState(false);
  const [addEduOpen, setAddEduOpen] = useState(false);
  const [skillsOpen, setSkillsOpen] = useState(false);
  const [prefsOpen, setPrefsOpen] = useState(false);
  const [logsResumeId, setLogsResumeId] = useState<string | null>(null);
  const [parsedPreview, setParsedPreview] = useState<ParsedResumeResponse | null>(null);
  const [parsingResume, setParsingResume] = useState(false);
  const [applyingParsed, setApplyingParsed] = useState(false);

  const [headline, setHeadline] = useState('');
  const [bio, setBio] = useState('');
  const [location, setLocation] = useState('');
  const [openToWork, setOpenToWork] = useState(false);

  const [expForm, setExpForm] = useState({
    companyName: '',
    jobTitle: '',
    location: '',
    workMode: 'REMOTE' as WorkMode,
    startDate: '',
    endDate: '',
    isCurrent: false,
    description: '',
  });

  const [eduForm, setEduForm] = useState({
    institutionName: '',
    degree: '',
    fieldOfStudy: '',
    startDate: '',
    endDate: '',
    isOngoing: false,
    grade: '',
    description: '',
  });

  const [selectedSkillIds, setSelectedSkillIds] = useState<number[]>([]);
  const [selectedJobTypes, setSelectedJobTypes] = useState<JobType[]>([]);
  const [selectedWorkModes, setSelectedWorkModes] = useState<WorkMode[]>([]);
  const [selectedRoleIds, setSelectedRoleIds] = useState<number[]>([]);
  const [selectedLocationIds, setSelectedLocationIds] = useState<number[]>([]);
  const [uploadPrimary, setUploadPrimary] = useState(true);

  const profileQuery = useQuery({ queryKey: ['profile-me'], queryFn: profileApi.getMe });
  const expQuery = useQuery({ queryKey: ['profile-experiences'], queryFn: profileApi.getExperiences });
  const eduQuery = useQuery({ queryKey: ['profile-educations'], queryFn: profileApi.getEducations });
  const skillsQuery = useQuery({ queryKey: ['profile-skills'], queryFn: profileApi.getSkills });
  const prefsQuery = useQuery({ queryKey: ['profile-prefs'], queryFn: profileApi.getPreferences });
  const resumesQuery = useQuery({ queryKey: ['profile-resumes'], queryFn: profileApi.getResumes });

  const allSkillsQuery = useQuery({ queryKey: ['meta-skills'], queryFn: () => metadataApi.searchSkills() });
  const allRolesQuery = useQuery({ queryKey: ['meta-roles'], queryFn: () => metadataApi.searchJobRoles() });
  const allLocationsQuery = useQuery({ queryKey: ['meta-locations'], queryFn: () => metadataApi.searchLocations() });

  const logsQuery = useQuery({
    queryKey: ['resume-logs', logsResumeId],
    queryFn: () => profileApi.getResumeDownloadLogs(logsResumeId!),
    enabled: Boolean(logsResumeId),
  });

  const refreshProfile = () => queryClient.invalidateQueries({ queryKey: ['profile-me'] });

  const updateProfileMutation = useMutation({
    mutationFn: () => profileApi.updateMe({ headline, bio, location, openToWork }),
    onSuccess: () => {
      refreshProfile();
      setEditProfileOpen(false);
      showToast('Profile updated!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const addExpMutation = useMutation({
    mutationFn: () =>
      profileApi.addExperience({
        ...expForm,
        endDate: expForm.isCurrent ? undefined : expForm.endDate || undefined,
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['profile-experiences'] });
      refreshProfile();
      setAddExpOpen(false);
      setExpForm({
        companyName: '',
        jobTitle: '',
        location: '',
        workMode: 'REMOTE',
        startDate: '',
        endDate: '',
        isCurrent: false,
        description: '',
      });
      showToast('Experience added!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const deleteExpMutation = useMutation({
    mutationFn: profileApi.deleteExperience,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['profile-experiences'] });
      refreshProfile();
      showToast('Experience removed.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const addEduMutation = useMutation({
    mutationFn: () =>
      profileApi.addEducation({
        ...eduForm,
        startDate: eduForm.startDate || undefined,
        endDate: eduForm.isOngoing ? undefined : eduForm.endDate || undefined,
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['profile-educations'] });
      refreshProfile();
      setAddEduOpen(false);
      setEduForm({
        institutionName: '',
        degree: '',
        fieldOfStudy: '',
        startDate: '',
        endDate: '',
        isOngoing: false,
        grade: '',
        description: '',
      });
      showToast('Education added!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const deleteEduMutation = useMutation({
    mutationFn: profileApi.deleteEducation,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['profile-educations'] });
      refreshProfile();
      showToast('Education removed.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const updateSkillsMutation = useMutation({
    mutationFn: () => profileApi.updateSkills(selectedSkillIds),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['profile-skills'] });
      refreshProfile();
      setSkillsOpen(false);
      showToast('Skills updated!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const updatePrefsMutation = useMutation({
    mutationFn: () =>
      profileApi.updatePreferences({
        jobTypes: selectedJobTypes,
        workModes: selectedWorkModes,
        roleIds: selectedRoleIds,
        locationIds: selectedLocationIds,
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['profile-prefs'] });
      setPrefsOpen(false);
      showToast('Job preferences saved!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const uploadResumeMutation = useMutation({
    mutationFn: (file: File) => profileApi.uploadResume(file, uploadPrimary),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['profile-resumes'] });
      showToast('Resume PDF uploaded securely!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const setPrimaryMutation = useMutation({
    mutationFn: profileApi.setPrimaryResume,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['profile-resumes'] });
      showToast('Primary resume updated.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const deleteResumeMutation = useMutation({
    mutationFn: profileApi.deleteResume,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['profile-resumes'] });
      showToast('Resume deleted.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const handleDownloadOwnResume = async (resumeId: string, fileName: string) => {
    try {
      const blob = await profileApi.downloadResumeBlob(resumeId);
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = fileName;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      showToast(toApiError(err).message, 'error');
    }
  };

  if (profileQuery.isLoading) return <Spinner label="Loading profile..." />;
  const profile = profileQuery.data;
  if (!profile) return null;

  const openEditProfile = () => {
    setHeadline(profile.headline ?? '');
    setBio(profile.bio ?? '');
    setLocation(profile.location ?? '');
    setOpenToWork(profile.openToWork);
    setEditProfileOpen(true);
  };

  const openSkillsModal = () => {
    setSelectedSkillIds(skillsQuery.data?.skills.map((s) => s.id) ?? []);
    setSkillsOpen(true);
  };

  const openPrefsModal = () => {
    setSelectedJobTypes(prefsQuery.data?.jobTypes ?? []);
    setSelectedWorkModes(prefsQuery.data?.workModes ?? []);
    setSelectedRoleIds(prefsQuery.data?.roles.map((r) => r.id) ?? []);
    setSelectedLocationIds(prefsQuery.data?.locations.map((l) => l.id) ?? []);
    setPrefsOpen(true);
  };

  const toggleItem = <T,>(arr: T[], item: T) =>
    arr.includes(item) ? arr.filter((x) => x !== item) : [...arr, item];

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      {/* Header Card */}
      <Card className="p-6">
        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
          <div className="flex items-start gap-4">
            <Avatar
              firstName={profile.firstName}
              lastName={profile.lastName}
              src={profile.profilePictureUrl}
              size="lg"
            />
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h1 className="text-2xl font-semibold text-slate-900">
                  {profile.firstName} {profile.lastName}
                </h1>
                {profile.openToWork && <Badge tone="emerald">Open to work</Badge>}
              </div>
              <p className="mt-1 text-sm text-slate-600">
                {profile.headline || 'No headline added yet.'}
              </p>
              {profile.location && <p className="mt-1 text-xs text-slate-500">{profile.location}</p>}
            </div>
          </div>
          <Button variant="secondary" onClick={openEditProfile}>
            Edit profile
          </Button>
        </div>

        {profile.bio && <p className="mt-4 whitespace-pre-wrap text-sm text-slate-700">{profile.bio}</p>}

        <div className="mt-5 rounded-xl bg-slate-50 p-4">
          <div className="flex items-center justify-between text-xs font-medium text-slate-600">
            <span className="flex items-center gap-2">
              Profile completion <StatusBadge status={profile.onboardingStatus} />
            </span>
            <span>{profile.completionPercentage}%</span>
          </div>
          <div className="mt-2 h-2 w-full overflow-hidden rounded-full bg-slate-200">
            <div
              className="h-full rounded-full bg-indigo-600 transition-all"
              style={{ width: `${profile.completionPercentage}%` }}
            />
          </div>
        </div>
      </Card>

      {/* Experience */}
      <Card className="p-6">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="flex items-center gap-2 text-lg font-semibold text-slate-900">
            <Briefcase className="h-5 w-5 text-indigo-600" />
            Experience
          </h2>
          <Button variant="secondary" size="sm" onClick={() => setAddExpOpen(true)}>
            <Plus className="h-4 w-4" /> Add
          </Button>
        </div>
        {expQuery.data?.length === 0 ? (
          <p className="text-sm text-slate-500">Add your work experience to boost your profile completion.</p>
        ) : (
          <ul className="divide-y divide-slate-100">
            {expQuery.data?.map((exp) => (
              <li key={exp.id} className="flex items-start justify-between gap-4 py-3 first:pt-0 last:pb-0">
                <div>
                  <p className="text-sm font-semibold text-slate-900">{exp.jobTitle}</p>
                  <p className="text-sm text-slate-600">
                    {exp.companyName}
                    {exp.workMode && ` · ${formatEnumLabel(exp.workMode)}`}
                  </p>
                  <p className="text-xs text-slate-500">
                    {formatDate(exp.startDate)} – {exp.isCurrent ? 'Present' : formatDate(exp.endDate)}
                    {exp.location && ` · ${exp.location}`}
                  </p>
                  {exp.description && <p className="mt-1.5 text-sm text-slate-700">{exp.description}</p>}
                </div>
                <button
                  type="button"
                  aria-label="Delete experience"
                  onClick={() => deleteExpMutation.mutate(exp.id)}
                  className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </li>
            ))}
          </ul>
        )}
      </Card>

      {/* Education */}
      <Card className="p-6">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="flex items-center gap-2 text-lg font-semibold text-slate-900">
            <GraduationCap className="h-5 w-5 text-indigo-600" />
            Education
          </h2>
          <Button variant="secondary" size="sm" onClick={() => setAddEduOpen(true)}>
            <Plus className="h-4 w-4" /> Add
          </Button>
        </div>
        {eduQuery.data?.length === 0 ? (
          <div className="flex items-center gap-3 text-sm text-slate-500">
            <img
              src="/assets/icon-education.jpg"
              alt=""
              className="h-10 w-10 object-contain mix-blend-multiply"
            />
            <p>Add your academic background.</p>
          </div>
        ) : (
          <ul className="divide-y divide-slate-100">
            {eduQuery.data?.map((edu) => (
              <li key={edu.id} className="flex items-start justify-between gap-4 py-3 first:pt-0 last:pb-0">
                <div>
                  <p className="text-sm font-semibold text-slate-900">{edu.institutionName}</p>
                  <p className="text-sm text-slate-600">
                    {[edu.degree, edu.fieldOfStudy].filter(Boolean).join(' · ') || 'Degree'}
                  </p>
                  <p className="text-xs text-slate-500">
                    {formatDate(edu.startDate)} – {edu.isOngoing ? 'Ongoing' : formatDate(edu.endDate)}
                    {edu.grade && ` · Grade: ${edu.grade}`}
                  </p>
                </div>
                <button
                  type="button"
                  aria-label="Delete education"
                  onClick={() => deleteEduMutation.mutate(edu.id)}
                  className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </li>
            ))}
          </ul>
        )}
      </Card>

      {/* Skills & Preferences */}
      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        <Card className="p-6">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-lg font-semibold text-slate-900">Skills</h2>
            <Button variant="secondary" size="sm" onClick={openSkillsModal}>
              Manage
            </Button>
          </div>
          {skillsQuery.data?.skills.length === 0 ? (
            <p className="text-sm text-slate-500">No skills selected yet.</p>
          ) : (
            <div className="flex flex-wrap gap-2">
              {skillsQuery.data?.skills.map((s) => (
                <Badge key={s.id} tone="indigo">
                  {s.name}
                </Badge>
              ))}
            </div>
          )}
        </Card>

        <Card className="p-6">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-lg font-semibold text-slate-900">Job preferences</h2>
            <Button variant="secondary" size="sm" onClick={openPrefsModal}>
              Edit
            </Button>
          </div>
          <div className="space-y-2 text-sm text-slate-700">
            <p>
              <span className="font-medium text-slate-500">Types: </span>
              {prefsQuery.data?.jobTypes.map(formatEnumLabel).join(', ') || 'Any'}
            </p>
            <p>
              <span className="font-medium text-slate-500">Modes: </span>
              {prefsQuery.data?.workModes.map(formatEnumLabel).join(', ') || 'Any'}
            </p>
            <p>
              <span className="font-medium text-slate-500">Roles: </span>
              {prefsQuery.data?.roles.map((r) => r.name).join(', ') || 'Any'}
            </p>
            <p>
              <span className="font-medium text-slate-500">Locations: </span>
              {prefsQuery.data?.locations.map((l) => l.displayName).join(', ') || 'Any'}
            </p>
          </div>
        </Card>
      </div>

      {/* Resumes (Local PDF Upload + Audit Logs) */}
      <Card className="p-6">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="flex items-center gap-2 text-lg font-semibold text-slate-900">
              <FileText className="h-5 w-5 text-indigo-600" />
              Resumes (PDF)
            </h2>
            <p className="text-xs text-slate-500">
              PDF only (max 5 MB). Recruiters must verify an OTP before downloading.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-3">
            <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-navy-900 hover:bg-slate-50">
              <Sparkles className="h-3.5 w-3.5 text-gold-600" />
              {parsingResume ? 'Parsing...' : 'Auto-fill from PDF'}
              <input
                type="file"
                accept="application/pdf,.pdf"
                className="visually-hidden"
                disabled={parsingResume}
                onChange={async (e) => {
                  const file = e.target.files?.[0];
                  e.target.value = '';
                  if (!file) return;
                  setParsingResume(true);
                  try {
                    const parsed = await profileApi.parseResume(file);
                    setParsedPreview(parsed);
                  } catch (err) {
                    showToast(toApiError(err).message, 'error');
                  } finally {
                    setParsingResume(false);
                  }
                }}
              />
            </label>
            <label className="flex items-center gap-1.5 text-xs text-slate-600">
              <input
                type="checkbox"
                checked={uploadPrimary}
                onChange={(e) => setUploadPrimary(e.target.checked)}
                className="accent-indigo-600"
              />
              Set primary
            </label>
            <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-700">
              <Upload className="h-3.5 w-3.5" />
              {uploadResumeMutation.isPending ? 'Uploading...' : 'Upload PDF'}
              <input
                type="file"
                accept="application/pdf,.pdf"
                className="visually-hidden"
                disabled={uploadResumeMutation.isPending}
                onChange={(e) => {
                  const file = e.target.files?.[0];
                  if (file) uploadResumeMutation.mutate(file);
                  e.target.value = '';
                }}
              />
            </label>
          </div>
        </div>

        {resumesQuery.data?.length === 0 ? (
          <EmptyState
            icon={
              <img
                src="/assets/icon-certificate.png"
                alt=""
                className="h-12 w-12 object-contain mix-blend-multiply"
              />
            }
            title="No resumes uploaded"
            description="Upload a PDF resume so you can attach it when applying to jobs."
          />
        ) : (
          <ul className="divide-y divide-slate-100">
            {resumesQuery.data?.map((r) => (
              <li key={r.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                <div className="flex items-center gap-3">
                  <FileText className="h-5 w-5 text-slate-400" />
                  <div>
                    <p className="flex items-center gap-2 text-sm font-medium text-slate-900">
                      {r.fileName}
                      {r.isPrimary && <Badge tone="indigo">Primary</Badge>}
                    </p>
                    <p className="text-xs text-slate-500">{formatFileSize(r.fileSize)}</p>
                  </div>
                </div>
                <div className="flex items-center gap-1.5">
                  {!r.isPrimary && (
                    <Button variant="ghost" size="sm" onClick={() => setPrimaryMutation.mutate(r.id)}>
                      <Star className="h-3.5 w-3.5" /> Set primary
                    </Button>
                  )}
                  <Button
                    variant="secondary"
                    size="sm"
                    onClick={() => handleDownloadOwnResume(r.id, r.fileName)}
                  >
                    <Download className="h-3.5 w-3.5" /> Download
                  </Button>
                  <Button variant="ghost" size="sm" onClick={() => setLogsResumeId(r.id)}>
                    <History className="h-3.5 w-3.5" /> Access log
                  </Button>
                  <Button variant="ghost" size="sm" onClick={() => deleteResumeMutation.mutate(r.id)}>
                    <Trash2 className="h-3.5 w-3.5 text-rose-500" />
                  </Button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </Card>

      {/* Resume Parse Preview Modal */}
      <Modal
        open={parsedPreview !== null}
        onClose={() => setParsedPreview(null)}
        title="Review Parsed Resume"
      >
        {parsedPreview && (
          <div className="space-y-4">
            <p className="text-xs text-slate-500">
              Review what we extracted before applying. Existing entries will not be deleted.
            </p>
            <div className="space-y-2 rounded-xl bg-slate-50 p-4 text-sm">
              <p>
                <span className="font-semibold text-slate-700">Headline:</span>{' '}
                {parsedPreview.suggestedHeadline || '—'}
              </p>
              <p>
                <span className="font-semibold text-slate-700">Location:</span>{' '}
                {parsedPreview.suggestedLocation || '—'}
              </p>
              <p>
                <span className="font-semibold text-slate-700">Matched Skills:</span>{' '}
                {parsedPreview.matchedSkills.length > 0
                  ? parsedPreview.matchedSkills.map((s) => s.name).join(', ')
                  : '—'}
              </p>
              <p>
                <span className="font-semibold text-slate-700">Bio:</span>{' '}
                {parsedPreview.suggestedBio ? `${parsedPreview.suggestedBio.slice(0, 140)}...` : '—'}
              </p>
            </div>
            {parsedPreview.warnings.length > 0 && (
              <p className="rounded-lg bg-amber-50 p-2.5 text-xs text-amber-800">
                {parsedPreview.warnings.join(' ')}
              </p>
            )}
            <div className="flex justify-end gap-2">
              <Button variant="secondary" onClick={() => setParsedPreview(null)}>
                Cancel
              </Button>
              <Button
                loading={applyingParsed}
                onClick={async () => {
                  setApplyingParsed(true);
                  try {
                    if (
                      parsedPreview.suggestedHeadline ||
                      parsedPreview.suggestedLocation ||
                      parsedPreview.suggestedBio
                    ) {
                      await profileApi.updateMe({
                        headline: parsedPreview.suggestedHeadline ?? undefined,
                        location: parsedPreview.suggestedLocation ?? undefined,
                        bio: parsedPreview.suggestedBio ?? undefined,
                      });
                    }
                    if (parsedPreview.matchedSkills.length > 0) {
                      const existingIds = skillsQuery.data?.skills.map((s) => s.id) ?? [];
                      const merged = Array.from(
                        new Set([...existingIds, ...parsedPreview.matchedSkills.map((s) => s.id)])
                      );
                      await profileApi.updateSkills(merged);
                    }
                    queryClient.invalidateQueries({ queryKey: ['profile-me'] });
                    queryClient.invalidateQueries({ queryKey: ['profile-skills'] });
                    setParsedPreview(null);
                    showToast('Profile updated from resume!');
                  } catch (err) {
                    showToast(toApiError(err).message, 'error');
                  } finally {
                    setApplyingParsed(false);
                  }
                }}
              >
                Apply to Profile
              </Button>
            </div>
          </div>
        )}
      </Modal>

      {/* Edit Profile Modal */}
      <Modal open={editProfileOpen} onClose={() => setEditProfileOpen(false)} title="Edit profile">
        <form
          onSubmit={(e: FormEvent) => {
            e.preventDefault();
            updateProfileMutation.mutate();
          }}
          className="space-y-4"
        >
          <Input
            label="Headline"
            value={headline}
            onChange={(e) => setHeadline(e.target.value)}
            maxLength={220}
            placeholder="e.g., Java Full-Stack Developer"
          />
          <Input
            label="Current location"
            value={location}
            onChange={(e) => setLocation(e.target.value)}
            maxLength={150}
            placeholder="e.g., Hyderabad, India"
          />
          <Textarea label="Bio" value={bio} onChange={(e) => setBio(e.target.value)} rows={4} />
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              checked={openToWork}
              onChange={(e) => setOpenToWork(e.target.checked)}
              className="accent-indigo-600"
            />
            Show &ldquo;Open to work&rdquo; badge to recruiters
          </label>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" onClick={() => setEditProfileOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={updateProfileMutation.isPending}>
              Save changes
            </Button>
          </div>
        </form>
      </Modal>

      {/* Add Experience Modal */}
      <Modal open={addExpOpen} onClose={() => setAddExpOpen(false)} title="Add experience">
        <form
          onSubmit={(e: FormEvent) => {
            e.preventDefault();
            addExpMutation.mutate();
          }}
          className="space-y-3"
        >
          <Input
            label="Job title"
            required
            value={expForm.jobTitle}
            onChange={(e) => setExpForm({ ...expForm, jobTitle: e.target.value })}
          />
          <Input
            label="Company name"
            required
            value={expForm.companyName}
            onChange={(e) => setExpForm({ ...expForm, companyName: e.target.value })}
          />
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <Input
              label="Location"
              value={expForm.location}
              onChange={(e) => setExpForm({ ...expForm, location: e.target.value })}
            />
            <Select
              label="Work mode"
              value={expForm.workMode}
              onChange={(e) => setExpForm({ ...expForm, workMode: e.target.value as WorkMode })}
            >
              {WORK_MODES.map((m) => (
                <option key={m} value={m}>
                  {formatEnumLabel(m)}
                </option>
              ))}
            </Select>
          </div>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <Input
              label="Start date"
              type="date"
              required
              value={expForm.startDate}
              onChange={(e) => setExpForm({ ...expForm, startDate: e.target.value })}
            />
            {!expForm.isCurrent && (
              <Input
                label="End date"
                type="date"
                value={expForm.endDate}
                onChange={(e) => setExpForm({ ...expForm, endDate: e.target.value })}
              />
            )}
          </div>
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              checked={expForm.isCurrent}
              onChange={(e) => setExpForm({ ...expForm, isCurrent: e.target.checked })}
              className="accent-indigo-600"
            />
            I currently work here
          </label>
          <Textarea
            label="Description"
            value={expForm.description}
            onChange={(e) => setExpForm({ ...expForm, description: e.target.value })}
          />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" onClick={() => setAddExpOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={addExpMutation.isPending}>
              Save experience
            </Button>
          </div>
        </form>
      </Modal>

      {/* Add Education Modal */}
      <Modal open={addEduOpen} onClose={() => setAddEduOpen(false)} title="Add education">
        <form
          onSubmit={(e: FormEvent) => {
            e.preventDefault();
            addEduMutation.mutate();
          }}
          className="space-y-3"
        >
          <Input
            label="Institution"
            required
            value={eduForm.institutionName}
            onChange={(e) => setEduForm({ ...eduForm, institutionName: e.target.value })}
          />
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <Input
              label="Degree"
              value={eduForm.degree}
              onChange={(e) => setEduForm({ ...eduForm, degree: e.target.value })}
            />
            <Input
              label="Field of study"
              value={eduForm.fieldOfStudy}
              onChange={(e) => setEduForm({ ...eduForm, fieldOfStudy: e.target.value })}
            />
          </div>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <Input
              label="Start date"
              type="date"
              value={eduForm.startDate}
              onChange={(e) => setEduForm({ ...eduForm, startDate: e.target.value })}
            />
            {!eduForm.isOngoing && (
              <Input
                label="End date"
                type="date"
                value={eduForm.endDate}
                onChange={(e) => setEduForm({ ...eduForm, endDate: e.target.value })}
              />
            )}
          </div>
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              checked={eduForm.isOngoing}
              onChange={(e) => setEduForm({ ...eduForm, isOngoing: e.target.checked })}
              className="accent-indigo-600"
            />
            Currently studying here
          </label>
          <Input
            label="Grade / GPA"
            value={eduForm.grade}
            onChange={(e) => setEduForm({ ...eduForm, grade: e.target.value })}
          />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" onClick={() => setAddEduOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={addEduMutation.isPending}>
              Save education
            </Button>
          </div>
        </form>
      </Modal>

      {/* Skills Modal */}
      <Modal open={skillsOpen} onClose={() => setSkillsOpen(false)} title="Manage skills" maxWidthClass="max-w-xl">
        <div className="max-h-72 overflow-y-auto">
          <div className="flex flex-wrap gap-2">
            {allSkillsQuery.data?.map((s) => {
              const active = selectedSkillIds.includes(s.id);
              return (
                <button
                  key={s.id}
                  type="button"
                  onClick={() => setSelectedSkillIds((prev) => toggleItem(prev, s.id))}
                  className={`cursor-pointer rounded-full border px-3 py-1 text-xs font-medium transition-colors ${
                    active
                      ? 'border-indigo-600 bg-indigo-600 text-white'
                      : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-50'
                  }`}
                >
                  {s.name}
                </button>
              );
            })}
          </div>
        </div>
        <div className="mt-5 flex justify-end gap-2">
          <Button variant="secondary" onClick={() => setSkillsOpen(false)}>
            Cancel
          </Button>
          <Button loading={updateSkillsMutation.isPending} onClick={() => updateSkillsMutation.mutate()}>
            Save skills ({selectedSkillIds.length})
          </Button>
        </div>
      </Modal>

      {/* Preferences Modal */}
      <Modal open={prefsOpen} onClose={() => setPrefsOpen(false)} title="Job preferences" maxWidthClass="max-w-xl">
        <div className="space-y-4">
          <fieldset>
            <legend className="mb-1.5 text-sm font-medium text-slate-700">Job types</legend>
            <div className="flex flex-wrap gap-2">
              {JOB_TYPES.map((jt) => (
                <button
                  key={jt}
                  type="button"
                  onClick={() => setSelectedJobTypes((prev) => toggleItem(prev, jt))}
                  className={`cursor-pointer rounded-full border px-3 py-1 text-xs font-medium ${
                    selectedJobTypes.includes(jt)
                      ? 'border-indigo-600 bg-indigo-600 text-white'
                      : 'border-slate-300 text-slate-700'
                  }`}
                >
                  {formatEnumLabel(jt)}
                </button>
              ))}
            </div>
          </fieldset>

          <fieldset>
            <legend className="mb-1.5 text-sm font-medium text-slate-700">Work modes</legend>
            <div className="flex flex-wrap gap-2">
              {WORK_MODES.map((wm) => (
                <button
                  key={wm}
                  type="button"
                  onClick={() => setSelectedWorkModes((prev) => toggleItem(prev, wm))}
                  className={`cursor-pointer rounded-full border px-3 py-1 text-xs font-medium ${
                    selectedWorkModes.includes(wm)
                      ? 'border-indigo-600 bg-indigo-600 text-white'
                      : 'border-slate-300 text-slate-700'
                  }`}
                >
                  {formatEnumLabel(wm)}
                </button>
              ))}
            </div>
          </fieldset>

          <fieldset>
            <legend className="mb-1.5 text-sm font-medium text-slate-700">Preferred roles</legend>
            <div className="flex max-h-32 flex-wrap gap-1.5 overflow-y-auto">
              {allRolesQuery.data?.map((r) => (
                <button
                  key={r.id}
                  type="button"
                  onClick={() => setSelectedRoleIds((prev) => toggleItem(prev, r.id))}
                  className={`cursor-pointer rounded-full border px-2.5 py-1 text-xs ${
                    selectedRoleIds.includes(r.id)
                      ? 'border-indigo-600 bg-indigo-50 font-medium text-indigo-700'
                      : 'border-slate-200 text-slate-600'
                  }`}
                >
                  {r.name}
                </button>
              ))}
            </div>
          </fieldset>

          <fieldset>
            <legend className="mb-1.5 text-sm font-medium text-slate-700">Preferred locations</legend>
            <div className="flex max-h-32 flex-wrap gap-1.5 overflow-y-auto">
              {allLocationsQuery.data?.map((l) => (
                <button
                  key={l.id}
                  type="button"
                  onClick={() => setSelectedLocationIds((prev) => toggleItem(prev, l.id))}
                  className={`cursor-pointer rounded-full border px-2.5 py-1 text-xs ${
                    selectedLocationIds.includes(l.id)
                      ? 'border-indigo-600 bg-indigo-50 font-medium text-indigo-700'
                      : 'border-slate-200 text-slate-600'
                  }`}
                >
                  {l.displayName}
                </button>
              ))}
            </div>
          </fieldset>

          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" onClick={() => setPrefsOpen(false)}>
              Cancel
            </Button>
            <Button loading={updatePrefsMutation.isPending} onClick={() => updatePrefsMutation.mutate()}>
              Save preferences
            </Button>
          </div>
        </div>
      </Modal>

      {/* Resume Access Logs Modal */}
      <Modal
        open={Boolean(logsResumeId)}
        onClose={() => setLogsResumeId(null)}
        title="Resume download audit log"
      >
        {logsQuery.isLoading ? (
          <Spinner label="Loading logs..." />
        ) : logsQuery.data?.length === 0 ? (
          <p className="py-4 text-sm text-slate-500">No recruiters have downloaded this resume yet.</p>
        ) : (
          <ul className="divide-y divide-slate-100">
            {logsQuery.data?.map((log) => (
              <li key={log.id} className="py-3 text-sm">
                <p className="font-medium text-slate-900">{log.downloadedByName}</p>
                <p className="text-xs text-slate-500">
                  {log.downloadedByEmail} · {new Date(log.downloadedAt).toLocaleString()}
                </p>
              </li>
            ))}
          </ul>
        )}
      </Modal>
    </div>
  );
}
