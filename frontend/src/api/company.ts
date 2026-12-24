import { apiClient } from '../lib/apiClient';
import type {
  ApiResponse,
  CompanyMemberResponse,
  CompanyMemberRole,
  CompanyMemberStatus,
  CompanyResponse,
  EmptyResponse,
  PaginatedResponse,
} from '../types/api';

export const companyApi = {
  async list(params?: { q?: string; page?: number; size?: number }) {
    const res = await apiClient.get<PaginatedResponse<CompanyResponse>>('/api/v1/companies', { params });
    return res.data;
  },

  async getMine() {
    const res = await apiClient.get<ApiResponse<CompanyResponse[]>>('/api/v1/companies/me');
    return res.data.data;
  },

  async getById(companyId: string) {
    const res = await apiClient.get<ApiResponse<CompanyResponse>>(`/api/v1/companies/${companyId}`);
    return res.data.data;
  },

  async create(payload: {
    name: string;
    website?: string;
    industry?: string;
    description?: string;
    logoUrl?: string;
  }) {
    const res = await apiClient.post<ApiResponse<CompanyResponse>>('/api/v1/companies', payload);
    return res.data.data;
  },

  async update(
    companyId: string,
    payload: { name?: string; website?: string; industry?: string; description?: string; logoUrl?: string }
  ) {
    const res = await apiClient.patch<ApiResponse<CompanyResponse>>(`/api/v1/companies/${companyId}`, payload);
    return res.data.data;
  },

  async remove(companyId: string) {
    const res = await apiClient.delete<EmptyResponse>(`/api/v1/companies/${companyId}`);
    return res.data;
  },

  async requestToJoin(companyId: string) {
    const res = await apiClient.post<ApiResponse<CompanyMemberResponse>>(
      `/api/v1/companies/${companyId}/join-requests`
    );
    return res.data.data;
  },

  async getMembers(companyId: string, status?: CompanyMemberStatus) {
    const res = await apiClient.get<ApiResponse<CompanyMemberResponse[]>>(
      `/api/v1/companies/${companyId}/members`,
      { params: status ? { status } : undefined }
    );
    return res.data.data;
  },

  async inviteMember(companyId: string, email: string, memberRole: CompanyMemberRole) {
    const res = await apiClient.post<ApiResponse<CompanyMemberResponse>>(
      `/api/v1/companies/${companyId}/members`,
      { email, memberRole }
    );
    return res.data.data;
  },

  async approveMember(companyId: string, memberId: string) {
    const res = await apiClient.patch<ApiResponse<CompanyMemberResponse>>(
      `/api/v1/companies/${companyId}/members/${memberId}/approve`
    );
    return res.data.data;
  },

  async rejectMember(companyId: string, memberId: string) {
    const res = await apiClient.patch<ApiResponse<CompanyMemberResponse>>(
      `/api/v1/companies/${companyId}/members/${memberId}/reject`
    );
    return res.data.data;
  },

  async updateMemberRole(companyId: string, memberId: string, memberRole: CompanyMemberRole) {
    const res = await apiClient.patch<ApiResponse<CompanyMemberResponse>>(
      `/api/v1/companies/${companyId}/members/${memberId}/role`,
      { memberRole }
    );
    return res.data.data;
  },

  async removeMember(companyId: string, memberId: string) {
    const res = await apiClient.delete<EmptyResponse>(
      `/api/v1/companies/${companyId}/members/${memberId}`
    );
    return res.data;
  },
};
