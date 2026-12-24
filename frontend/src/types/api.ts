export type UserRole = 'ROLE_USER' | 'ROLE_RECRUITER' | 'ROLE_ADMIN';

export type JobType = 'FULL_TIME' | 'PART_TIME' | 'CONTRACT' | 'INTERNSHIP' | 'FREELANCE';
export type WorkMode = 'REMOTE' | 'HYBRID' | 'ONSITE';
export type OnboardingStatus = 'NOT_STARTED' | 'IN_PROGRESS' | 'COMPLETED';
export type ProfileSection =
  | 'HEADLINE'
  | 'BIO'
  | 'LOCATION'
  | 'PROFILE_PICTURE'
  | 'EDUCATION'
  | 'EXPERIENCE'
  | 'SKILLS'
  | 'CONTACT';
export type ProfileVisibility = 'PUBLIC' | 'CONNECTIONS_ONLY' | 'PRIVATE';

export type CompanyMemberRole = 'OWNER' | 'ADMIN' | 'RECRUITER';
export type CompanyMemberStatus = 'PENDING' | 'ACTIVE' | 'REJECTED' | 'REMOVED';
export type ConnectionStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';
export type JobStatus = 'DRAFT' | 'OPEN' | 'CLOSED';
export type JobApplicationStatus =
  | 'APPLIED'
  | 'REVIEWING'
  | 'SHORTLISTED'
  | 'INTERVIEW'
  | 'OFFERED'
  | 'REJECTED'
  | 'WITHDRAWN';
export type PostVisibility = 'PUBLIC' | 'CONNECTIONS_ONLY';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface EmptyResponse {
  success: boolean;
  message: string;
}

export interface PaginatedResponse<T> {
  success: boolean;
  message: string;
  data: T[];
  timestamp: string;
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ErrorResponse {
  success: false;
  status: number;
  message: string;
  errors: string[];
  timestamp: string;
}

export interface UserDto {
  firstName: string;
  lastName: string;
  email: string;
  roles: UserRole[];
}

export interface AuthResponse {
  user: UserDto;
  tokenType: string;
  accessToken: string;
  refreshToken: string;
  expiresAt: string;
}

export interface RegisterResponse {
  userId: string;
  email: string;
}

export interface ProfileResponse {
  id: string;
  userId: string;
  firstName: string;
  lastName: string;
  headline: string | null;
  bio: string | null;
  location: string | null;
  profilePictureUrl: string | null;
  openToWork: boolean;
  completionPercentage: number;
  onboardingStatus: OnboardingStatus;
}

export interface DiscoverProfileResponse {
  profileId: string;
  userId: string;
  firstName: string;
  lastName: string;
  headline: string | null;
  location: string | null;
  profilePictureUrl: string | null;
  highlightLabel: string | null;
  openToWork: boolean;
  connectionState: 'NONE' | 'PENDING_SENT' | 'PENDING_RECEIVED';
  connectionId: string | null;
}

export interface EducationResponse {
  id: string;
  institutionName: string;
  degree: string | null;
  fieldOfStudy: string | null;
  startDate: string | null;
  endDate: string | null;
  isOngoing: boolean;
  grade: string | null;
  description: string | null;
}

export interface ExperienceResponse {
  id: string;
  companyName: string;
  jobTitle: string;
  location: string | null;
  workMode: WorkMode | null;
  startDate: string;
  endDate: string | null;
  isCurrent: boolean;
  description: string | null;
}

export interface SkillResponse {
  id: number;
  name: string;
  category: string | null;
}

export interface JobRoleResponse {
  id: number;
  name: string;
}

export interface LocationResponse {
  id: number;
  displayName: string;
  isRemote: boolean;
}

export interface ProfileSkillsResponse {
  skills: SkillResponse[];
}

export interface PreferencesResponse {
  jobTypes: JobType[];
  workModes: WorkMode[];
  roles: JobRoleResponse[];
  locations: LocationResponse[];
}

export interface VisibilitySettingResponse {
  section: ProfileSection;
  visibility: ProfileVisibility;
}

export interface PrivacyResponse {
  settings: VisibilitySettingResponse[];
}

export interface ResumeResponse {
  id: string;
  fileName: string;
  fileUrl: string;
  fileSize: number | null;
  isPrimary: boolean;
}

export interface ParsedEducation {
  institutionName: string;
  degree: string | null;
  fieldOfStudy: string | null;
  startYear: string | null;
  endYear: string | null;
  isOngoing: boolean;
  grade: string | null;
  description: string | null;
}

export interface ParsedExperience {
  companyName: string;
  jobTitle: string;
  startYear: string | null;
  endYear: string | null;
  isCurrent: boolean;
  description: string | null;
}

export interface ParsedResumeResponse {
  parserUsed: 'GEMINI_TEXT' | 'GEMINI_VISION' | 'HEURISTIC_FALLBACK' | 'NONE';
  suggestedHeadline: string | null;
  suggestedBio: string | null;
  suggestedLocation: string | null;
  matchedSkills: SkillResponse[];
  unmatchedSkills: string[];
  educations: ParsedEducation[];
  experiences: ParsedExperience[];
  warnings: string[];
}

export interface CompleteOnboardingRequest {
  headline: string;
  location: string;
  bio?: string;
  openToWork?: boolean;
  skillIds: number[];
}

export interface ResumeDownloadTokenResponse {
  downloadToken: string;
  expiresInSeconds: number;
  downloadUrl: string;
}

export interface ResumeDownloadLogResponse {
  id: string;
  resumeId: string;
  downloadedByUserId: string;
  downloadedByName: string;
  downloadedByEmail: string;
  downloadedAt: string;
}

export interface CompanyResponse {
  id: string;
  name: string;
  website: string | null;
  industry: string | null;
  description: string | null;
  logoUrl: string | null;
  createdAt: string;
}

export interface CompanyMemberResponse {
  id: string;
  companyId: string;
  userId: string;
  firstName: string;
  lastName: string;
  email: string;
  memberRole: CompanyMemberRole;
  status: CompanyMemberStatus;
}

export interface ConnectionResponse {
  id: string;
  requesterUserId: string;
  requesterFirstName: string;
  requesterLastName: string;
  recipientUserId: string;
  recipientFirstName: string;
  recipientLastName: string;
  status: ConnectionStatus;
  createdAt: string;
}

export interface JobResponse {
  id: string;
  companyId: string;
  companyName: string;
  postedByUserId: string;
  role: JobRoleResponse | null;
  location: LocationResponse | null;
  title: string;
  description: string;
  jobType: JobType;
  workMode: WorkMode;
  minExperienceYears: number | null;
  maxExperienceYears: number | null;
  salaryMin: number | null;
  salaryMax: number | null;
  salaryCurrency: string | null;
  status: JobStatus;
  applicationDeadline: string | null;
  skills: SkillResponse[];
  createdAt: string;
}

export interface JobApplicationResponse {
  id: string;
  jobId: string;
  jobTitle: string;
  companyId: string;
  companyName: string;
  applicantUserId: string;
  applicantFirstName: string;
  applicantLastName: string;
  applicantEmail: string;
  resumeId: string | null;
  resumeFileName: string | null;
  resumeFileUrl: string | null;
  coverLetter: string | null;
  status: JobApplicationStatus;
  createdAt: string;
}

export interface PostResponse {
  id: string;
  authorUserId: string;
  authorFirstName: string;
  authorLastName: string;
  content: string;
  mediaUrl: string | null;
  visibility: PostVisibility;
  likesCount: number;
  commentsCount: number;
  likedByMe: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface PostCommentResponse {
  id: string;
  postId: string;
  authorUserId: string;
  authorFirstName: string;
  authorLastName: string;
  content: string;
  createdAt: string;
}
