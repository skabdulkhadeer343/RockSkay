import { apiClient } from '../lib/apiClient';
import type {
  ApiResponse,
  AuthResponse,
  EmptyResponse,
  RegisterResponse,
  UserRole,
} from '../types/api';

export const authApi = {
  async register(payload: {
    firstName: string;
    lastName: string;
    email: string;
    password: string;
    role: Extract<UserRole, 'ROLE_USER' | 'ROLE_RECRUITER'>;
  }) {
    const res = await apiClient.post<ApiResponse<RegisterResponse>>('/api/v1/auth/register', payload);
    return res.data.data;
  },

  async login(payload: { email: string; password: string }) {
    const res = await apiClient.post<ApiResponse<AuthResponse>>('/api/v1/auth/login', payload);
    return res.data.data;
  },

  async logout(refreshToken: string) {
    const res = await apiClient.post<EmptyResponse>('/api/v1/auth/logout', { refreshToken });
    return res.data;
  },

  async sendEmailVerificationOtp(email: string) {
    const res = await apiClient.post<EmptyResponse>('/api/v1/auth/email-verification/send-otp', {
      email,
    });
    return res.data;
  },

  async verifyEmailOtp(email: string, otp: string) {
    const res = await apiClient.post<EmptyResponse>('/api/v1/auth/email-verification/verify-otp', {
      email,
      otp,
    });
    return res.data;
  },

  async sendPasswordResetOtp(email: string) {
    const res = await apiClient.post<EmptyResponse>('/api/v1/auth/password-reset/send', { email });
    return res.data;
  },

  async verifyPasswordReset(email: string, otp: string, newPassword: string) {
    const res = await apiClient.post<EmptyResponse>('/api/v1/auth/password-reset/verify', {
      email,
      otp,
      newPassword,
    });
    return res.data;
  },

  async sendAccountDeleteOtp() {
    const res = await apiClient.post<EmptyResponse>('/api/v1/account/delete/send');
    return res.data;
  },

  async verifyAccountDelete(otp: string) {
    const res = await apiClient.post<EmptyResponse>('/api/v1/account/delete/verify', { otp });
    return res.data;
  },
};
