import { useEffect, useRef, useState, type ChangeEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import {
  AlertTriangle,
  ArrowLeft,
  ArrowRight,
  Briefcase,
  Check,
  CheckCircle2,
  FileText,
  GraduationCap,
  Plus,
  Search,
  Sparkles,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import { metadataApi, profileApi } from '../../api/profile';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { toApiError } from '../../lib/apiClient';
import type {
  JobType,
  ParsedResumeResponse,
  SkillResponse,
  WorkMode,
} from '../../types/api';
import { Button } from '../../components/ui/Button';
import { ErrorBanner, Spinner } from '../../components/ui/Feedback';

interface DraftExperience {
  id: string;
  companyName: string;
  jobTitle: string;
  startDate: string; // YYYY-MM-DD
  endDate: string;
  isCurrent: boolean;
  description: string;
}

interface DraftEducation {
  id: string;
  institutionName: string;
  degree: string;
  fieldOfStudy: string;
  startDate: string;
  endDate: string;
  isOngoing: boolean;
  grade: string;
  description: string;
}

const JOB_TYPES: { value: JobType; label: string }[] = [
  { value: 'FULL_TIME', label: 'Full-time' },
  { value: 'INTERNSHIP', label: 'Internship' },
  { value: 'PART_TIME', label: 'Part-time' },
  { value: 'CONTRACT', label: 'Contract' },
  { value: 'FREELANCE', label: 'Freelance' },
];

const WORK_MODES: { value: WorkMode; label: string }[] = [
  { value: 'REMOTE', label: 'Remote' },
  { value: 'HYBRID', label: 'Hybrid' },
  { value: 'ONSITE', label: 'On-site' },
];

const STEPS = [
  { number: 1, title: 'Resume', subtitle: 'Optional quick fill' },
  { number: 2, title: 'Essentials', subtitle: 'Required' },
  { number: 3, title: 'Skills', subtitle: 'Min. 1 skill' },
  { number: 4, title: 'Background', subtitle: 'Optional' },
];

function yearToIsoDate(year: string | null | undefined, fallback: string): string {
  if (year && /^\d{4}$/.test(year.trim())) {
    return `${year.trim()}-01-01`;
  }
  return fallback;
}

function parserBadgeLabel(parserUsed: ParsedResumeResponse['parserUsed']): string {
  switch (parserUsed) {
    case 'GEMINI_TEXT':
      return 'AI Extracted';
    case 'GEMINI_VISION':
      return 'AI Vision OCR';
    case 'HEURISTIC_FALLBACK':
      return 'Quick Parse';
    default:
      return 'No text found';
  }
}

export function OnboardingPage() {
  const { user, logout } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const fileInputRef = useRef<HTMLInputElement>(null);

  const [step, setStep] = useState(1);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  // Step 1: Resume upload & parse
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [saveAsPrimary, setSaveAsPrimary] = useState(true);
  const [parsing, setParsing] = useState(false);
  const [parsedResult, setParsedResult] = useState<ParsedResumeResponse | null>(null);

  // Step 2: Essentials
  const [headline, setHeadline] = useState('');
  const [location, setLocation] = useState('');
  const [bio, setBio] = useState('');
  const [openToWork, setOpenToWork] = useState(true);

  // Step 3: Skills & preferences
  const [skillSearch, setSkillSearch] = useState('');
  const [selectedSkills, setSelectedSkills] = useState<SkillResponse[]>([]);
  const [jobTypes, setJobTypes] = useState<JobType[]>([]);
  const [workModes, setWorkModes] = useState<WorkMode[]>([]);

  // Step 4: Experience & Education drafts
  const [experiences, setExperiences] = useState<DraftExperience[]>([]);
  const [educations, setEducations] = useState<DraftEducation[]>([]);

  const meQuery = useQuery({ queryKey: ['profile-me'], queryFn: profileApi.getMe });

  const skillsQuery = useQuery({
    queryKey: ['metadata-skills', skillSearch],
    queryFn: () => metadataApi.searchSkills(skillSearch || undefined),
  });

  const locationsQuery = useQuery({
    queryKey: ['metadata-locations', location],
    queryFn: () => metadataApi.searchLocations(location || undefined),
    enabled: step === 2,
  });

  // Pre-seed from existing profile if partially filled
  useEffect(() => {
    const p = meQuery.data;
    if (!p) return;
    if (!headline && p.headline) setHeadline(p.headline);
    if (!location && p.location) setLocation(p.location);
    if (!bio && p.bio) setBio(p.bio);
  }, [meQuery.data]); // eslint-disable-line react-hooks/exhaustive-deps

  const handleFileChange = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.type !== 'application/pdf' && !file.name.toLowerCase().endsWith('.pdf')) {
      setError('Please select a PDF file.');
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      setError('Resume file must be 5 MB or smaller.');
      return;
    }

    setError(null);
    setSelectedFile(file);
    setParsing(true);
    try {
      const parsed = await profileApi.parseResume(file);
      setParsedResult(parsed);

      if (parsed.suggestedHeadline) setHeadline(parsed.suggestedHeadline);
      if (parsed.suggestedLocation) setLocation(parsed.suggestedLocation);
      if (parsed.suggestedBio) setBio(parsed.suggestedBio);
      if (parsed.matchedSkills.length > 0) {
        setSelectedSkills((prev) => {
          const map = new Map(prev.map((s) => [s.id, s]));
          parsed.matchedSkills.forEach((s) => map.set(s.id, s));
          return Array.from(map.values());
        });
      }
      if (parsed.experiences.length > 0) {
        setExperiences(
          parsed.experiences.map((exp, idx) => ({
            id: `exp-${Date.now()}-${idx}`,
            companyName: exp.companyName,
            jobTitle: exp.jobTitle,
            startDate: yearToIsoDate(exp.startYear, '2023-01-01'),
            endDate: exp.isCurrent ? '' : yearToIsoDate(exp.endYear, ''),
            isCurrent: exp.isCurrent,
            description: exp.description ?? '',
          }))
        );
      }
      if (parsed.educations.length > 0) {
        setEducations(
          parsed.educations.map((edu, idx) => ({
            id: `edu-${Date.now()}-${idx}`,
            institutionName: edu.institutionName,
            degree: edu.degree ?? '',
            fieldOfStudy: edu.fieldOfStudy ?? '',
            startDate: yearToIsoDate(edu.startYear, ''),
            endDate: edu.isOngoing ? '' : yearToIsoDate(edu.endYear, ''),
            isOngoing: edu.isOngoing,
            grade: edu.grade ?? '',
            description: edu.description ?? '',
          }))
        );
      }

      showToast(
        parsed.parserUsed === 'NONE'
          ? 'No selectable text detected. You can fill details manually.'
          : 'Resume parsed! Review the pre-filled details in the next steps.'
      );
    } catch (err) {
      setError(toApiError(err).message);
      setParsedResult(null);
    } finally {
      setParsing(false);
    }
  };

  const toggleSkill = (skill: SkillResponse) => {
    setSelectedSkills((prev) =>
      prev.some((s) => s.id === skill.id)
        ? prev.filter((s) => s.id !== skill.id)
        : [...prev, skill]
    );
  };

  const toggleJobType = (jt: JobType) => {
    setJobTypes((prev) => (prev.includes(jt) ? prev.filter((x) => x !== jt) : [...prev, jt]));
  };

  const toggleWorkMode = (wm: WorkMode) => {
    setWorkModes((prev) => (prev.includes(wm) ? prev.filter((x) => x !== wm) : [...prev, wm]));
  };

  const handleNext = () => {
    setError(null);
    if (step === 2) {
      if (!headline.trim()) {
        setError('Please enter your professional headline to continue.');
        return;
      }
      if (!location.trim()) {
        setError('Please enter your current location to continue.');
        return;
      }
    }
    if (step === 3 && selectedSkills.length === 0) {
      setError('Please select at least one skill to continue.');
      return;
    }
    setStep((s) => Math.min(4, s + 1));
  };

  const handleFinish = async () => {
    setError(null);
    if (!headline.trim() || !location.trim() || selectedSkills.length === 0) {
      setError('Please complete your headline, location, and at least one skill.');
      return;
    }

    setSubmitting(true);
    try {
      // 1. Save uploaded resume if requested
      if (selectedFile && saveAsPrimary) {
        await profileApi.uploadResume(selectedFile, true);
      }

      // 2. Save optional preferences if selected
      if (jobTypes.length > 0 || workModes.length > 0) {
        await profileApi.updatePreferences({
          jobTypes,
          workModes,
          roleIds: [],
          locationIds: [],
        });
      }

      // 3. Save optional experiences
      for (const exp of experiences) {
        if (!exp.companyName.trim() || !exp.jobTitle.trim() || !exp.startDate) continue;
        await profileApi.addExperience({
          companyName: exp.companyName.trim(),
          jobTitle: exp.jobTitle.trim(),
          startDate: exp.startDate,
          endDate: exp.isCurrent ? undefined : exp.endDate || undefined,
          isCurrent: exp.isCurrent,
          description: exp.description.trim() || undefined,
        });
      }

      // 4. Save optional educations
      for (const edu of educations) {
        if (!edu.institutionName.trim()) continue;
        await profileApi.addEducation({
          institutionName: edu.institutionName.trim(),
          degree: edu.degree.trim() || undefined,
          fieldOfStudy: edu.fieldOfStudy.trim() || undefined,
          startDate: edu.startDate || undefined,
          endDate: edu.isOngoing ? undefined : edu.endDate || undefined,
          isOngoing: edu.isOngoing,
          grade: edu.grade.trim() || undefined,
          description: edu.description.trim() || undefined,
        });
      }

      // 5. Complete onboarding (marks status = COMPLETED)
      await profileApi.completeOnboarding({
        headline: headline.trim(),
        location: location.trim(),
        bio: bio.trim() || undefined,
        openToWork,
        skillIds: selectedSkills.map((s) => s.id),
      });

      await queryClient.invalidateQueries({ queryKey: ['profile-me'] });
      showToast('Welcome to RockSkay! Your profile is ready.');
      navigate('/feed', { replace: true });
    } catch (err) {
      setError(toApiError(err).message);
    } finally {
      setSubmitting(false);
    }
  };

  const addBlankExperience = () => {
    setExperiences((prev) => [
      ...prev,
      {
        id: `exp-${Date.now()}`,
        companyName: '',
        jobTitle: '',
        startDate: '2024-01-01',
        endDate: '',
        isCurrent: true,
        description: '',
      },
    ]);
  };

  const addBlankEducation = () => {
    setEducations((prev) => [
      ...prev,
      {
        id: `edu-${Date.now()}`,
        institutionName: '',
        degree: '',
        fieldOfStudy: '',
        startDate: '',
        endDate: '',
        isOngoing: true,
        grade: '',
        description: '',
      },
    ]);
  };

  const availableSkills = (skillsQuery.data ?? []).filter(
    (s) => !selectedSkills.some((sel) => sel.id === s.id)
  );

  return (
    <div className="min-h-screen bg-slate-50">
      {/* Top minimal brand bar */}
      <header className="border-b border-slate-200/80 bg-white">
        <div className="mx-auto flex max-w-4xl items-center justify-between px-4 py-3.5 sm:px-6">
          <div className="flex items-center gap-2.5">
            <img
              src="/assets/rockskay-logo.png"
              alt="RockSkay crest"
              className="h-9 w-auto object-contain"
            />
            <div className="leading-none">
              <span className="font-display block text-lg font-extrabold tracking-tight text-navy-950">
                ROCKSKAY
              </span>
              <span className="block font-serif text-[10px] italic text-gold-600">
                Profile Setup
              </span>
            </div>
          </div>

          <button
            type="button"
            onClick={async () => {
              await logout();
              navigate('/login', { replace: true });
            }}
            className="cursor-pointer text-xs font-semibold text-slate-500 transition-colors hover:text-navy-900"
          >
            Sign out
          </button>
        </div>
      </header>

      <main className="mx-auto max-w-3xl px-4 py-8 sm:px-6 sm:py-10">
        {/* Intro */}
        <div className="text-center">
          <h1 className="text-3xl font-extrabold tracking-tight text-navy-950">
            Welcome{user?.firstName ? `, ${user.firstName}` : ''}
          </h1>
          <p className="mt-1.5 text-sm text-slate-500">
            Set up your professional identity in under 2 minutes. Only headline, location, and one
            skill are required.
          </p>
        </div>

        {/* Stepper */}
        <nav aria-label="Onboarding progress" className="mt-8">
          <ol className="grid grid-cols-4 gap-2 sm:gap-4">
            {STEPS.map((s) => {
              const active = step === s.number;
              const done = step > s.number;
              return (
                <li key={s.number} className="flex flex-col items-center text-center">
                  <button
                    type="button"
                    onClick={() => s.number < step && setStep(s.number)}
                    disabled={s.number > step}
                    className={`flex h-9 w-9 items-center justify-center rounded-full text-xs font-bold transition-all ${
                      done
                        ? 'cursor-pointer bg-gold-500 text-navy-950'
                        : active
                          ? 'bg-navy-950 text-white ring-4 ring-navy-950/10'
                          : 'bg-slate-200 text-slate-500'
                    }`}
                  >
                    {done ? <Check className="h-4 w-4" /> : s.number}
                  </button>
                  <span
                    className={`mt-2 text-xs font-bold ${active ? 'text-navy-950' : 'text-slate-500'}`}
                  >
                    {s.title}
                  </span>
                  <span className="hidden text-[10px] text-slate-400 sm:block">{s.subtitle}</span>
                </li>
              );
            })}
          </ol>
        </nav>

        {/* Card body */}
        <div className="mt-7 overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-sm">
          {/* Thin gold/navy top accent */}
          <div
            className="h-1.5 w-full bg-navy-950"
            style={{
              backgroundImage: 'linear-gradient(90deg, #091326 0%, #1e407d 65%, #e5b342 100%)',
            }}
          />

          <div className="p-6 sm:p-8">
            {error && (
              <div className="mb-5">
                <ErrorBanner message={error} />
              </div>
            )}

            {/* STEP 1: Resume Quick Start */}
            {step === 1 && (
              <div className="space-y-6">
                <div>
                  <h2 className="text-xl font-bold text-navy-950">
                    Quick-start with your resume
                  </h2>
                  <p className="mt-1 text-sm text-slate-500">
                    Upload a PDF resume and we&apos;ll extract your headline, summary, skills,
                    experience, and education so you can review and tweak them instead of typing
                    from scratch.
                  </p>
                </div>

                <input
                  ref={fileInputRef}
                  type="file"
                  accept="application/pdf,.pdf"
                  onChange={handleFileChange}
                  className="hidden"
                />

                <button
                  type="button"
                  onClick={() => fileInputRef.current?.click()}
                  disabled={parsing}
                  className="flex w-full cursor-pointer flex-col items-center justify-center rounded-2xl border-2 border-dashed border-slate-300 bg-slate-50/70 px-6 py-10 text-center transition-colors hover:border-navy-600 hover:bg-navy-50/40 disabled:cursor-wait"
                >
                  {parsing ? (
                    <>
                      <Spinner />
                      <p className="mt-2 text-sm font-semibold text-navy-950">
                        Extracting details from your resume...
                      </p>
                      <p className="mt-0.5 text-xs text-slate-500">This usually takes a moment.</p>
                    </>
                  ) : selectedFile ? (
                    <>
                      <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-navy-950 text-gold-400">
                        <FileText className="h-6 w-6" />
                      </div>
                      <p className="mt-3 text-sm font-semibold text-navy-950">
                        {selectedFile.name}
                      </p>
                      <p className="mt-0.5 text-xs text-slate-500">
                        {(selectedFile.size / 1024).toFixed(0)} KB · Click to replace
                      </p>
                    </>
                  ) : (
                    <>
                      <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-navy-950/10 text-navy-900">
                        <Upload className="h-6 w-6" />
                      </div>
                      <p className="mt-3 text-sm font-semibold text-navy-950">
                        Click to upload your PDF resume
                      </p>
                      <p className="mt-0.5 text-xs text-slate-500">
                        PDF only · Maximum 5 MB · Never saved without your confirmation
                      </p>
                    </>
                  )}
                </button>

                {selectedFile && (
                  <label className="flex cursor-pointer items-center gap-2.5 text-sm text-slate-700">
                    <input
                      type="checkbox"
                      checked={saveAsPrimary}
                      onChange={(e) => setSaveAsPrimary(e.target.checked)}
                      className="h-4 w-4 rounded border-slate-300 text-navy-900 focus:ring-navy-600"
                    />
                    Save this PDF as my primary resume
                  </label>
                )}

                {parsedResult && (
                  <div className="rounded-xl border border-slate-200 bg-slate-50 p-4">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-2 text-sm font-bold text-navy-950">
                        <CheckCircle2 className="h-4 w-4 text-emerald-600" />
                        Resume Preview Ready
                      </div>
                      <span className="inline-flex items-center gap-1 rounded-full bg-navy-950 px-2.5 py-0.5 text-[10px] font-bold uppercase tracking-wider text-gold-400">
                        <Sparkles className="h-3 w-3" />
                        {parserBadgeLabel(parsedResult.parserUsed)}
                      </span>
                    </div>

                    <div className="mt-3 grid grid-cols-2 gap-3 text-xs sm:grid-cols-4">
                      <div className="rounded-lg bg-white p-2.5 shadow-xs">
                        <p className="text-slate-400">Headline</p>
                        <p className="mt-0.5 truncate font-semibold text-navy-950">
                          {parsedResult.suggestedHeadline || '—'}
                        </p>
                      </div>
                      <div className="rounded-lg bg-white p-2.5 shadow-xs">
                        <p className="text-slate-400">Location</p>
                        <p className="mt-0.5 truncate font-semibold text-navy-950">
                          {parsedResult.suggestedLocation || '—'}
                        </p>
                      </div>
                      <div className="rounded-lg bg-white p-2.5 shadow-xs">
                        <p className="text-slate-400">Skills matched</p>
                        <p className="mt-0.5 font-semibold text-navy-950">
                          {parsedResult.matchedSkills.length} found
                        </p>
                      </div>
                      <div className="rounded-lg bg-white p-2.5 shadow-xs">
                        <p className="text-slate-400">History</p>
                        <p className="mt-0.5 font-semibold text-navy-950">
                          {parsedResult.experiences.length} exp · {parsedResult.educations.length}{' '}
                          edu
                        </p>
                      </div>
                    </div>

                    {parsedResult.warnings.length > 0 && (
                      <div className="mt-3 flex items-start gap-2 rounded-lg border border-amber-200 bg-amber-50 p-2.5 text-xs text-amber-800">
                        <AlertTriangle className="mt-0.5 h-3.5 w-3.5 shrink-0" />
                        <span>{parsedResult.warnings.join(' ')}</span>
                      </div>
                    )}
                  </div>
                )}
              </div>
            )}

            {/* STEP 2: Essentials */}
            {step === 2 && (
              <div className="space-y-5">
                <div>
                  <h2 className="text-xl font-bold text-navy-950">The essentials</h2>
                  <p className="mt-1 text-sm text-slate-500">
                    Help recruiters and peers instantly understand who you are.
                  </p>
                </div>

                <div>
                  <label className="mb-1.5 block text-xs font-bold uppercase tracking-wider text-slate-600">
                    Headline <span className="text-rose-600">*</span>
                  </label>
                  <input
                    type="text"
                    maxLength={220}
                    required
                    value={headline}
                    onChange={(e) => setHeadline(e.target.value)}
                    placeholder="e.g. Full Stack Java Developer | Spring Boot & React"
                    className="w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm text-slate-900 focus:border-navy-600 focus:bg-white focus:outline-none focus:ring-2 focus:ring-navy-600/15"
                  />
                </div>

                <div>
                  <label className="mb-1.5 block text-xs font-bold uppercase tracking-wider text-slate-600">
                    Current Location <span className="text-rose-600">*</span>
                  </label>
                  <input
                    type="text"
                    maxLength={150}
                    required
                    list="rockskay-locations"
                    value={location}
                    onChange={(e) => setLocation(e.target.value)}
                    placeholder="e.g. Hyderabad, India"
                    className="w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm text-slate-900 focus:border-navy-600 focus:bg-white focus:outline-none focus:ring-2 focus:ring-navy-600/15"
                  />
                  <datalist id="rockskay-locations">
                    {(locationsQuery.data ?? []).map((loc) => (
                      <option key={loc.id} value={loc.displayName} />
                    ))}
                  </datalist>
                </div>

                <div>
                  <label className="mb-1.5 block text-xs font-bold uppercase tracking-wider text-slate-600">
                    Short Bio <span className="font-normal text-slate-400">(optional)</span>
                  </label>
                  <textarea
                    rows={4}
                    maxLength={2000}
                    value={bio}
                    onChange={(e) => setBio(e.target.value)}
                    placeholder="Share a quick 2–3 sentence summary about your background, interests, and goals..."
                    className="w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm text-slate-900 focus:border-navy-600 focus:bg-white focus:outline-none focus:ring-2 focus:ring-navy-600/15"
                  />
                </div>

                <label className="flex cursor-pointer items-center justify-between rounded-xl border border-slate-200 bg-slate-50 px-4 py-3">
                  <div>
                    <p className="text-sm font-semibold text-navy-950">Open to work</p>
                    <p className="text-xs text-slate-500">
                      Let recruiters know you&apos;re open to new opportunities.
                    </p>
                  </div>
                  <input
                    type="checkbox"
                    checked={openToWork}
                    onChange={(e) => setOpenToWork(e.target.checked)}
                    className="h-4 w-4 rounded border-slate-300 text-navy-900 focus:ring-navy-600"
                  />
                </label>
              </div>
            )}

            {/* STEP 3: Skills & Career Preferences */}
            {step === 3 && (
              <div className="space-y-6">
                <div>
                  <h2 className="text-xl font-bold text-navy-950">Skills &amp; preferences</h2>
                  <p className="mt-1 text-sm text-slate-500">
                    Select at least <strong className="text-navy-950">1 skill</strong> so jobs and
                    people can match with you.
                  </p>
                </div>

                {/* Selected skills */}
                <div>
                  <p className="mb-2 text-xs font-bold uppercase tracking-wider text-slate-600">
                    Selected Skills ({selectedSkills.length}){' '}
                    <span className="text-rose-600">*</span>
                  </p>
                  {selectedSkills.length === 0 ? (
                    <p className="rounded-xl border border-dashed border-slate-200 bg-slate-50 px-4 py-3 text-xs text-slate-500">
                      No skills selected yet. Search below to add skills.
                    </p>
                  ) : (
                    <div className="flex flex-wrap gap-2">
                      {selectedSkills.map((skill) => (
                        <button
                          key={skill.id}
                          type="button"
                          onClick={() => toggleSkill(skill)}
                          className="inline-flex cursor-pointer items-center gap-1.5 rounded-full bg-navy-950 px-3 py-1.5 text-xs font-semibold text-white transition-colors hover:bg-navy-800"
                        >
                          {skill.name}
                          <X className="h-3.5 w-3.5 text-gold-400" />
                        </button>
                      ))}
                    </div>
                  )}
                </div>

                {/* Search catalog */}
                <div>
                  <div className="relative">
                    <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400" />
                    <input
                      type="search"
                      value={skillSearch}
                      onChange={(e) => setSkillSearch(e.target.value)}
                      placeholder="Search skills (e.g. Java, React, SQL, Spring Boot)..."
                      className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2.5 pr-4 pl-10 text-sm focus:border-navy-600 focus:bg-white focus:outline-none focus:ring-2 focus:ring-navy-600/15"
                    />
                  </div>
                  <div className="mt-3 flex max-h-44 flex-wrap gap-2 overflow-y-auto pr-1">
                    {skillsQuery.isLoading ? (
                      <Spinner />
                    ) : (
                      availableSkills.slice(0, 30).map((skill) => (
                        <button
                          key={skill.id}
                          type="button"
                          onClick={() => toggleSkill(skill)}
                          className="cursor-pointer rounded-full border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 transition-colors hover:border-navy-600 hover:bg-navy-50 hover:text-navy-950"
                        >
                          + {skill.name}
                        </button>
                      ))
                    )}
                  </div>
                </div>

                {/* Optional preferences */}
                <div className="grid gap-5 border-t border-slate-100 pt-5 sm:grid-cols-2">
                  <div>
                    <p className="mb-2 text-xs font-bold uppercase tracking-wider text-slate-600">
                      Job Types <span className="font-normal text-slate-400">(optional)</span>
                    </p>
                    <div className="flex flex-wrap gap-2">
                      {JOB_TYPES.map((jt) => {
                        const active = jobTypes.includes(jt.value);
                        return (
                          <button
                            key={jt.value}
                            type="button"
                            onClick={() => toggleJobType(jt.value)}
                            className={`cursor-pointer rounded-lg border px-3 py-1.5 text-xs font-semibold transition-colors ${
                              active
                                ? 'border-navy-950 bg-navy-950 text-gold-400'
                                : 'border-slate-200 bg-white text-slate-600 hover:border-slate-300'
                            }`}
                          >
                            {jt.label}
                          </button>
                        );
                      })}
                    </div>
                  </div>

                  <div>
                    <p className="mb-2 text-xs font-bold uppercase tracking-wider text-slate-600">
                      Work Modes <span className="font-normal text-slate-400">(optional)</span>
                    </p>
                    <div className="flex flex-wrap gap-2">
                      {WORK_MODES.map((wm) => {
                        const active = workModes.includes(wm.value);
                        return (
                          <button
                            key={wm.value}
                            type="button"
                            onClick={() => toggleWorkMode(wm.value)}
                            className={`cursor-pointer rounded-lg border px-3 py-1.5 text-xs font-semibold transition-colors ${
                              active
                                ? 'border-navy-950 bg-navy-950 text-gold-400'
                                : 'border-slate-200 bg-white text-slate-600 hover:border-slate-300'
                            }`}
                          >
                            {wm.label}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                </div>
              </div>
            )}

            {/* STEP 4: Experience & Education (Optional Review) */}
            {step === 4 && (
              <div className="space-y-6">
                <div>
                  <h2 className="text-xl font-bold text-navy-950">Review your background</h2>
                  <p className="mt-1 text-sm text-slate-500">
                    Optional — review any entries extracted from your resume, add more, or finish
                    and update them later from your Profile.
                  </p>
                </div>

                {/* Experiences */}
                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <h3 className="flex items-center gap-2 text-sm font-bold text-navy-950">
                      <Briefcase className="h-4 w-4 text-navy-700" />
                      Experience ({experiences.length})
                    </h3>
                    <button
                      type="button"
                      onClick={addBlankExperience}
                      className="inline-flex cursor-pointer items-center gap-1 text-xs font-bold text-navy-700 hover:underline"
                    >
                      <Plus className="h-3.5 w-3.5" /> Add
                    </button>
                  </div>

                  {experiences.map((exp) => (
                    <div
                      key={exp.id}
                      className="space-y-3 rounded-xl border border-slate-200 bg-slate-50 p-4"
                    >
                      <div className="grid gap-3 sm:grid-cols-2">
                        <input
                          type="text"
                          value={exp.jobTitle}
                          onChange={(e) =>
                            setExperiences((prev) =>
                              prev.map((x) =>
                                x.id === exp.id ? { ...x, jobTitle: e.target.value } : x
                              )
                            )
                          }
                          placeholder="Job title"
                          className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
                        />
                        <input
                          type="text"
                          value={exp.companyName}
                          onChange={(e) =>
                            setExperiences((prev) =>
                              prev.map((x) =>
                                x.id === exp.id ? { ...x, companyName: e.target.value } : x
                              )
                            )
                          }
                          placeholder="Company name"
                          className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
                        />
                      </div>
                      <textarea
                        rows={2}
                        value={exp.description}
                        onChange={(e) =>
                          setExperiences((prev) =>
                            prev.map((x) =>
                              x.id === exp.id ? { ...x, description: e.target.value } : x
                            )
                          )
                        }
                        placeholder="Key responsibilities or achievements (optional)"
                        className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
                      />
                      <div className="flex flex-wrap items-center gap-3">
                        <input
                          type="date"
                          value={exp.startDate}
                          onChange={(e) =>
                            setExperiences((prev) =>
                              prev.map((x) =>
                                x.id === exp.id ? { ...x, startDate: e.target.value } : x
                              )
                            )
                          }
                          className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs"
                        />
                        {!exp.isCurrent && (
                          <input
                            type="date"
                            value={exp.endDate}
                            onChange={(e) =>
                              setExperiences((prev) =>
                                prev.map((x) =>
                                  x.id === exp.id ? { ...x, endDate: e.target.value } : x
                                )
                              )
                            }
                            className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs"
                          />
                        )}
                        <label className="flex items-center gap-1.5 text-xs text-slate-600">
                          <input
                            type="checkbox"
                            checked={exp.isCurrent}
                            onChange={(e) =>
                              setExperiences((prev) =>
                                prev.map((x) =>
                                  x.id === exp.id ? { ...x, isCurrent: e.target.checked } : x
                                )
                              )
                            }
                          />
                          Current role
                        </label>
                        <button
                          type="button"
                          onClick={() =>
                            setExperiences((prev) => prev.filter((x) => x.id !== exp.id))
                          }
                          className="ml-auto cursor-pointer text-rose-500 hover:text-rose-700"
                          aria-label="Remove experience"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>

                {/* Educations */}
                <div className="space-y-3 border-t border-slate-100 pt-5">
                  <div className="flex items-center justify-between">
                    <h3 className="flex items-center gap-2 text-sm font-bold text-navy-950">
                      <GraduationCap className="h-4 w-4 text-navy-700" />
                      Education ({educations.length})
                    </h3>
                    <button
                      type="button"
                      onClick={addBlankEducation}
                      className="inline-flex cursor-pointer items-center gap-1 text-xs font-bold text-navy-700 hover:underline"
                    >
                      <Plus className="h-3.5 w-3.5" /> Add
                    </button>
                  </div>

                  {educations.map((edu) => (
                    <div
                      key={edu.id}
                      className="space-y-3 rounded-xl border border-slate-200 bg-slate-50 p-4"
                    >
                      <div className="grid gap-3 sm:grid-cols-2">
                        <input
                          type="text"
                          value={edu.institutionName}
                          onChange={(e) =>
                            setEducations((prev) =>
                              prev.map((x) =>
                                x.id === edu.id ? { ...x, institutionName: e.target.value } : x
                              )
                            )
                          }
                          placeholder="Institution / University"
                          className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
                        />
                        <input
                          type="text"
                          value={edu.degree}
                          onChange={(e) =>
                            setEducations((prev) =>
                              prev.map((x) =>
                                x.id === edu.id ? { ...x, degree: e.target.value } : x
                              )
                            )
                          }
                          placeholder="Degree (e.g. B.Tech)"
                          className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
                        />
                        <input
                          type="text"
                          value={edu.fieldOfStudy}
                          onChange={(e) =>
                            setEducations((prev) =>
                              prev.map((x) =>
                                x.id === edu.id ? { ...x, fieldOfStudy: e.target.value } : x
                              )
                            )
                          }
                          placeholder="Field of study (e.g. Computer Science)"
                          className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
                        />
                        <input
                          type="text"
                          maxLength={20}
                          value={edu.grade}
                          onChange={(e) =>
                            setEducations((prev) =>
                              prev.map((x) =>
                                x.id === edu.id ? { ...x, grade: e.target.value } : x
                              )
                            )
                          }
                          placeholder="Grade / CGPA (optional)"
                          className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
                        />
                      </div>
                      <textarea
                        rows={2}
                        value={edu.description}
                        onChange={(e) =>
                          setEducations((prev) =>
                            prev.map((x) =>
                              x.id === edu.id ? { ...x, description: e.target.value } : x
                            )
                          )
                        }
                        placeholder="Coursework, honors, or activities (optional)"
                        className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
                      />
                      <div className="flex flex-wrap items-center gap-3">
                        <input
                          type="date"
                          value={edu.startDate}
                          onChange={(e) =>
                            setEducations((prev) =>
                              prev.map((x) =>
                                x.id === edu.id ? { ...x, startDate: e.target.value } : x
                              )
                            )
                          }
                          className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs"
                        />
                        {!edu.isOngoing && (
                          <input
                            type="date"
                            value={edu.endDate}
                            onChange={(e) =>
                              setEducations((prev) =>
                                prev.map((x) =>
                                  x.id === edu.id ? { ...x, endDate: e.target.value } : x
                                )
                              )
                            }
                            className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs"
                          />
                        )}
                        <label className="flex items-center gap-1.5 text-xs text-slate-600">
                          <input
                            type="checkbox"
                            checked={edu.isOngoing}
                            onChange={(e) =>
                              setEducations((prev) =>
                                prev.map((x) =>
                                  x.id === edu.id ? { ...x, isOngoing: e.target.checked } : x
                                )
                              )
                            }
                          />
                          Currently studying
                        </label>
                        <button
                          type="button"
                          onClick={() =>
                            setEducations((prev) => prev.filter((x) => x.id !== edu.id))
                          }
                          className="ml-auto cursor-pointer text-rose-500 hover:text-rose-700"
                          aria-label="Remove education"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* Navigation footer */}
            <div className="mt-8 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-5">
              <div>
                {step > 1 ? (
                  <Button
                    type="button"
                    variant="secondary"
                    onClick={() => {
                      setError(null);
                      setStep((s) => s - 1);
                    }}
                  >
                    <ArrowLeft className="h-4 w-4" />
                    Back
                  </Button>
                ) : (
                  <button
                    type="button"
                    onClick={() => {
                      setError(null);
                      setStep(2);
                    }}
                    className="cursor-pointer text-xs font-semibold text-slate-500 hover:text-navy-900"
                  >
                    Skip &amp; fill manually →
                  </button>
                )}
              </div>

              {step < 4 ? (
                <Button
                  type="button"
                  onClick={handleNext}
                  className="bg-navy-950 px-6 hover:bg-navy-800"
                >
                  Continue
                  <ArrowRight className="h-4 w-4" />
                </Button>
              ) : (
                <Button
                  type="button"
                  loading={submitting}
                  onClick={handleFinish}
                  className="bg-navy-950 px-6 hover:bg-navy-800"
                >
                  Finish &amp; Enter RockSkay
                  <Check className="h-4 w-4" />
                </Button>
              )}
            </div>
          </div>
        </div>
      </main>
    </div>
  );
}
