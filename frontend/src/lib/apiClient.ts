import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios';
import type { ApiResponse, AuthResponse, ErrorResponse } from '../types/api';

const BASE_URL = import.meta.env.VITE_API_BASE_URL || '';

const STORAGE_KEY = 'rockskay_session';

export interface StoredSession {
  accessToken: string;
  refreshToken: string;
  user: AuthResponse['user'];
  expiresAt: string;
}

export function getStoredSession(): StoredSession | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    return JSON.parse(raw) as StoredSession;
  } catch {
    return null;
  }
}

export function setStoredSession(session: StoredSession | null) {
  if (!session) {
    localStorage.removeItem(STORAGE_KEY);
  } else {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
  }
}

export class ApiClientError extends Error {
  status: number;
  errors: string[];
  retryAfterSeconds?: number;

  constructor(status: number, message: string, errors: string[] = [], retryAfterSeconds?: number) {
    super(message);
    this.name = 'ApiClientError';
    this.status = status;
    this.errors = errors;
    this.retryAfterSeconds = retryAfterSeconds;
  }
}

export function toApiError(err: unknown): ApiClientError {
  if (err instanceof ApiClientError) return err;
  if (axios.isAxiosError(err)) {
    if (!err.response) {
      return new ApiClientError(
        0,
        'Unable to reach the server. Please check your connection and try again.'
      );
    }
    const status = err.response.status;
    const retryHeader = err.response.headers?.['retry-after'];
    const retryAfterSeconds = retryHeader ? Number(retryHeader) : undefined;
    const data = err.response.data as Partial<ErrorResponse> | undefined;

    let message = data?.message;
    if (status === 429 && retryAfterSeconds) {
      message = `Too many requests. Please wait ${retryAfterSeconds}s and try again.`;
    } else if (status === 413 && !message) {
      message = 'Uploaded file is too large. Maximum allowed size is 5 MB.';
    } else if (status >= 500 && !message) {
      message = 'Something went wrong on our end. Please try again in a moment.';
    }

    return new ApiClientError(
      status,
      message || 'Request could not be completed. Please try again.',
      data?.errors ?? [],
      retryAfterSeconds
    );
  }
  if (err instanceof Error) return new ApiClientError(0, err.message);
  return new ApiClientError(0, 'An unexpected error occurred.');
}

export const apiClient = axios.create({
  baseURL: BASE_URL,
  headers: { 'Content-Type': 'application/json' },
});

let sessionExpiredCallback: (() => void) | null = null;
export function onSessionExpired(cb: (() => void) | null) {
  sessionExpiredCallback = cb;
}

apiClient.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const session = getStoredSession();
  if (session?.accessToken && !config.headers.Authorization) {
    config.headers.Authorization = `Bearer ${session.accessToken}`;
  }
  if (config.data instanceof FormData) {
    // Let the browser set multipart/form-data with the proper boundary
    delete config.headers['Content-Type'];
  }
  return config;
});

// Single-flight refresh queue so parallel 401s trigger only one /auth/refresh call
let refreshPromise: Promise<string | null> | null = null;

async function refreshAccessToken(): Promise<string | null> {
  const session = getStoredSession();
  if (!session?.refreshToken) return null;

  try {
    const res = await axios.post<ApiResponse<AuthResponse>>(
      `${BASE_URL}/api/v1/auth/refresh`,
      { refreshToken: session.refreshToken },
      { headers: { 'Content-Type': 'application/json' } }
    );
    const updated = res.data.data;
    setStoredSession({
      accessToken: updated.accessToken,
      refreshToken: updated.refreshToken,
      user: updated.user,
      expiresAt: updated.expiresAt,
    });
    return updated.accessToken;
  } catch {
    setStoredSession(null);
    sessionExpiredCallback?.();
    return null;
  }
}

apiClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined;
    const url = original?.url ?? '';
    const isAuthRoute = url.includes('/api/v1/auth/');

    // Parse JSON ErrorResponse returned inside a Blob (e.g., failed resume download)
    if (error.response?.data instanceof Blob && error.response.data.type.includes('json')) {
      try {
        const text = await error.response.data.text();
        error.response.data = JSON.parse(text);
      } catch {
        // Keep default fallback if blob isn't valid JSON
      }
    }

    if (error.response?.status === 401 && original && !original._retry && !isAuthRoute) {
      original._retry = true;
      if (!refreshPromise) {
        refreshPromise = refreshAccessToken().finally(() => {
          refreshPromise = null;
        });
      }
      const newToken = await refreshPromise;
      if (newToken) {
        original.headers.Authorization = `Bearer ${newToken}`;
        return apiClient(original);
      }
    }

    return Promise.reject(toApiError(error));
  }
);
