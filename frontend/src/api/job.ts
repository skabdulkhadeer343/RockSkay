import { apiClient } from '../lib/apiClient';
import type {
  ApiResponse,
  EmptyResponse,
  JobApplicationResponse,
  JobApplicationStatus,
  JobResponse,
  JobStatus,
  JobType,
  PaginatedResponse,
  WorkMode,
} from '../types/api';

export const jobApi = {
  async search(params?: {
    q?: string;
    companyId?: string;
    roleId?: number;
    locationId?: number;
    jobType?: JobType;
    workMode?: WorkMode;
    page?: number;
    size?: number;
  }) {
    const res = await apiClient.get<PaginatedResponse<JobResponse>>('/api/v1/jobs', { params });
    return res.data;
  },

  async getById(jobId: string) {
    const res = await apiClient.get<ApiResponse<JobResponse>>(`/api/v1/jobs/${jobId}`);
    return res.data.data;
  },

  async create(payload: {
    companyId: string;
    roleId?: number;
    locationId?: number;
    title: string;
    description: string;
    jobType: JobType;
    workMode: WorkMode;
    minExperienceYears?: number;
    maxExperienceYears?: number;
    salaryMin?: number;
    salaryMax?: number;
    salaryCurrency?: string;
    status?: JobStatus;
    skillIds?: number[];
  }) {
    const res = await apiClient.post<ApiResponse<JobResponse>>('/api/v1/jobs', payload);
    return res.data.data;
  },

  async updateStatus(jobId: string, status: JobStatus) {
    const res = await apiClient.patch<ApiResponse<JobResponse>>(`/api/v1/jobs/${jobId}/status`, { status });
    return res.data.data;
  },

  async remove(jobId: string) {
    const res = await apiClient.delete<EmptyResponse>(`/api/v1/jobs/${jobId}`);
    return res.data;
  },

  async apply(jobId: string, payload: { resumeId?: string; coverLetter?: string }) {
    const res = await apiClient.post<ApiResponse<JobApplicationResponse>>(
      `/api/v1/jobs/${jobId}/apply`,
      payload
    );
    return res.data.data;
  },

  async getMyApplications(params?: { page?: number; size?: number }) {
    const res = await apiClient.get<PaginatedResponse<JobApplicationResponse>>(
      '/api/v1/jobs/applications/me',
      { params }
    );
    return res.data;
  },

  async withdrawApplication(applicationId: string) {
    const res = await apiClient.patch<ApiResponse<JobApplicationResponse>>(
      `/api/v1/jobs/applications/${applicationId}/withdraw`
    );
    return res.data.data;
  },

  async getJobApplications(jobId: string, params?: { status?: JobApplicationStatus; page?: number; size?: number }) {
    const res = await apiClient.get<PaginatedResponse<JobApplicationResponse>>(
      `/api/v1/jobs/${jobId}/applications`,
      { params }
    );
    return res.data;
  },

  async updateApplicationStatus(jobId: string, applicationId: string, status: JobApplicationStatus) {
    const res = await apiClient.patch<ApiResponse<JobApplicationResponse>>(
      `/api/v1/jobs/${jobId}/applications/${applicationId}/status`,
      { status }
    );
    return res.data.data;
  },
};
