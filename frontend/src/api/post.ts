import { apiClient } from '../lib/apiClient';
import type {
  ApiResponse,
  EmptyResponse,
  PaginatedResponse,
  PostCommentResponse,
  PostResponse,
  PostVisibility,
} from '../types/api';

export const postApi = {
  async getFeed(params?: { page?: number; size?: number }) {
    const res = await apiClient.get<PaginatedResponse<PostResponse>>('/api/v1/posts/feed', { params });
    return res.data;
  },

  async getUserPosts(userId: string, params?: { page?: number; size?: number }) {
    const res = await apiClient.get<PaginatedResponse<PostResponse>>(`/api/v1/posts/user/${userId}`, {
      params,
    });
    return res.data;
  },

  async create(payload: { content: string; mediaUrl?: string; visibility: PostVisibility }) {
    const res = await apiClient.post<ApiResponse<PostResponse>>('/api/v1/posts', payload);
    return res.data.data;
  },

  async remove(postId: string) {
    const res = await apiClient.delete<EmptyResponse>(`/api/v1/posts/${postId}`);
    return res.data;
  },

  async like(postId: string) {
    const res = await apiClient.post<ApiResponse<PostResponse>>(`/api/v1/posts/${postId}/like`);
    return res.data.data;
  },

  async unlike(postId: string) {
    const res = await apiClient.delete<ApiResponse<PostResponse>>(`/api/v1/posts/${postId}/like`);
    return res.data.data;
  },

  async getComments(postId: string, params?: { page?: number; size?: number }) {
    const res = await apiClient.get<PaginatedResponse<PostCommentResponse>>(
      `/api/v1/posts/${postId}/comments`,
      { params }
    );
    return res.data;
  },

  async addComment(postId: string, content: string) {
    const res = await apiClient.post<ApiResponse<PostCommentResponse>>(
      `/api/v1/posts/${postId}/comments`,
      { content }
    );
    return res.data.data;
  },

  async deleteComment(postId: string, commentId: string) {
    const res = await apiClient.delete<EmptyResponse>(
      `/api/v1/posts/${postId}/comments/${commentId}`
    );
    return res.data;
  },
};
