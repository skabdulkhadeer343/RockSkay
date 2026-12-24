import { apiClient } from '../lib/apiClient';
import type {
  ApiResponse,
  CompleteOnboardingRequest,
  EducationResponse,
  EmptyResponse,
  ExperienceResponse,
  JobRoleResponse,
  JobType,
  LocationResponse,
  PaginatedResponse,
  ParsedResumeResponse,
  PreferencesResponse,
  PrivacyResponse,
  DiscoverProfileResponse,
  ProfileResponse,
  ProfileSection,
  ProfileSkillsResponse,
  ProfileVisibility,
  ResumeDownloadLogResponse,
  ResumeDownloadTokenResponse,
  ResumeResponse,
  SkillResponse,
  WorkMode,
} from '../types/api';

export const profileApi = {
  async getMe() {
    const res = await apiClient.get<ApiResponse<ProfileResponse>>('/api/v1/profiles/me');
    return res.data.data;
  },

  async updateMe(payload: {
    headline?: string;
    bio?: string;
    location?: string;
    profilePictureUrl?: string;
    openToWork?: boolean;
  }) {
    const res = await apiClient.patch<ApiResponse<ProfileResponse>>('/api/v1/profiles/me', payload);
    return res.data.data;
  },

  async getById(profileId: string) {
    const res = await apiClient.get<ApiResponse<ProfileResponse>>(`/api/v1/profiles/${profileId}`);
    return res.data.data;
  },

  async discover(params?: { q?: string; page?: number; size?: number }) {
    const res = await apiClient.get<PaginatedResponse<DiscoverProfileResponse>>(
      '/api/v1/profiles/discover',
      { params }
    );
    return res.data;
  },

  async getEducations() {
    const res = await apiClient.get<ApiResponse<EducationResponse[]>>('/api/v1/profiles/me/educations');
    return res.data.data;
  },

  async addEducation(payload: {
    institutionName: string;
    degree?: string;
    fieldOfStudy?: string;
    startDate?: string;
    endDate?: string;
    isOngoing: boolean;
    grade?: string;
    description?: string;
  }) {
    const res = await apiClient.post<ApiResponse<EducationResponse>>('/api/v1/profiles/me/educations', payload);
    return res.data.data;
  },

  async deleteEducation(id: string) {
    const res = await apiClient.delete<EmptyResponse>(`/api/v1/profiles/me/educations/${id}`);
    return res.data;
  },

  async getExperiences() {
    const res = await apiClient.get<ApiResponse<ExperienceResponse[]>>('/api/v1/profiles/me/experiences');
    return res.data.data;
  },

  async addExperience(payload: {
    companyName: string;
    jobTitle: string;
    location?: string;
    workMode?: WorkMode;
    startDate: string;
    endDate?: string;
    isCurrent: boolean;
    description?: string;
  }) {
    const res = await apiClient.post<ApiResponse<ExperienceResponse>>('/api/v1/profiles/me/experiences', payload);
    return res.data.data;
  },

  async deleteExperience(id: string) {
    const res = await apiClient.delete<EmptyResponse>(`/api/v1/profiles/me/experiences/${id}`);
    return res.data;
  },

  async getSkills() {
    const res = await apiClient.get<ApiResponse<ProfileSkillsResponse>>('/api/v1/profiles/me/skills');
    return res.data.data;
  },

  async updateSkills(skillIds: number[]) {
    const res = await apiClient.put<ApiResponse<ProfileSkillsResponse>>('/api/v1/profiles/me/skills', { skillIds });
    return res.data.data;
  },

  async getPreferences() {
    const res = await apiClient.get<ApiResponse<PreferencesResponse>>('/api/v1/profiles/me/preferences');
    return res.data.data;
  },

  async updatePreferences(payload: {
    jobTypes: JobType[];
    workModes: WorkMode[];
    roleIds: number[];
    locationIds: number[];
  }) {
    const res = await apiClient.put<ApiResponse<PreferencesResponse>>('/api/v1/profiles/me/preferences', payload);
    return res.data.data;
  },

  async getPrivacy() {
    const res = await apiClient.get<ApiResponse<PrivacyResponse>>('/api/v1/profiles/me/privacy');
    return res.data.data;
  },

  async updatePrivacy(settings: { section: ProfileSection; visibility: ProfileVisibility }[]) {
    const res = await apiClient.put<ApiResponse<PrivacyResponse>>('/api/v1/profiles/me/privacy', { settings });
    return res.data.data;
  },

  async getResumes() {
    const res = await apiClient.get<ApiResponse<ResumeResponse[]>>('/api/v1/profiles/me/resumes');
    return res.data.data;
  },

  async uploadResume(file: File, isPrimary: boolean) {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('isPrimary', String(isPrimary));
    const res = await apiClient.post<ApiResponse<ResumeResponse>>(
      '/api/v1/profiles/me/resumes/upload',
      formData
    );
    return res.data.data;
  },

  async parseResume(file: File) {
    const formData = new FormData();
    formData.append('file', file);
    const res = await apiClient.post<ApiResponse<ParsedResumeResponse>>(
      '/api/v1/profiles/me/resumes/parse',
      formData
    );
    return res.data.data;
  },

  async completeOnboarding(payload: CompleteOnboardingRequest) {
    const res = await apiClient.post<ApiResponse<ProfileResponse>>(
      '/api/v1/profiles/me/onboarding/complete',
      payload
    );
    return res.data.data;
  },

  async setPrimaryResume(resumeId: string) {
    const res = await apiClient.patch<ApiResponse<ResumeResponse>>(
      `/api/v1/profiles/me/resumes/${resumeId}/primary`
    );
    return res.data.data;
  },

  async deleteResume(resumeId: string) {
    const res = await apiClient.delete<EmptyResponse>(`/api/v1/profiles/me/resumes/${resumeId}`);
    return res.data;
  },

  async sendResumeDownloadOtp(resumeId: string) {
    const res = await apiClient.post<EmptyResponse>(`/api/v1/resumes/${resumeId}/download/send-otp`);
    return res.data;
  },

  async verifyResumeDownloadOtp(resumeId: string, otp: string) {
    const res = await apiClient.post<ApiResponse<ResumeDownloadTokenResponse>>(
      `/api/v1/resumes/${resumeId}/download/verify-otp`,
      { otp }
    );
    return res.data.data;
  },

  async downloadResumeBlob(resumeId: string, token?: string) {
    const res = await apiClient.get(`/api/v1/resumes/${resumeId}/download`, {
      params: token ? { token } : undefined,
      responseType: 'blob',
    });
    return res.data as Blob;
  },

  async getResumeDownloadLogs(resumeId: string) {
    const res = await apiClient.get<ApiResponse<ResumeDownloadLogResponse[]>>(
      `/api/v1/resumes/${resumeId}/download-logs`
    );
    return res.data.data;
  },
};

export const metadataApi = {
  async searchSkills(q?: string) {
    const res = await apiClient.get<ApiResponse<SkillResponse[]>>('/api/v1/metadata/skills', {
      params: q ? { q } : undefined,
    });
    return res.data.data;
  },

  async searchJobRoles(q?: string) {
    const res = await apiClient.get<ApiResponse<JobRoleResponse[]>>('/api/v1/metadata/job-roles', {
      params: q ? { q } : undefined,
    });
    return res.data.data;
  },

  async searchLocations(q?: string) {
    const res = await apiClient.get<ApiResponse<LocationResponse[]>>('/api/v1/metadata/locations', {
      params: q ? { q } : undefined,
    });
    return res.data.data;
  },
};
