import { apiClient } from '../lib/apiClient';
import type { ApiResponse, ConnectionResponse, EmptyResponse } from '../types/api';

export const connectionApi = {
  async list() {
    const res = await apiClient.get<ApiResponse<ConnectionResponse[]>>('/api/v1/connections');
    return res.data.data;
  },

  async getIncoming() {
    const res = await apiClient.get<ApiResponse<ConnectionResponse[]>>(
      '/api/v1/connections/requests/incoming'
    );
    return res.data.data;
  },

  async getOutgoing() {
    const res = await apiClient.get<ApiResponse<ConnectionResponse[]>>(
      '/api/v1/connections/requests/outgoing'
    );
    return res.data.data;
  },

  async sendRequest(recipientUserId: string) {
    const res = await apiClient.post<ApiResponse<ConnectionResponse>>('/api/v1/connections/requests', {
      recipientUserId,
    });
    return res.data.data;
  },

  async accept(connectionId: string) {
    const res = await apiClient.patch<ApiResponse<ConnectionResponse>>(
      `/api/v1/connections/${connectionId}/accept`
    );
    return res.data.data;
  },

  async reject(connectionId: string) {
    const res = await apiClient.patch<EmptyResponse>(`/api/v1/connections/${connectionId}/reject`);
    return res.data;
  },

  async remove(connectionId: string) {
    const res = await apiClient.delete<EmptyResponse>(`/api/v1/connections/${connectionId}`);
    return res.data;
  },
};
