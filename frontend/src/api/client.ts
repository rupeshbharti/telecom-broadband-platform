import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';
import { ApiErrorResponse, TokenResponse } from '../types/api';

// Access token kept strictly in memory (never localStorage)
let inMemoryAccessToken: string | null = null;
let onAuthFailure: (() => void) | null = null;

export function setAccessToken(token: string | null) {
  inMemoryAccessToken = token;
}

export function getAccessToken(): string | null {
  return inMemoryAccessToken;
}

export function setAuthFailureHandler(handler: () => void) {
  onAuthFailure = handler;
}

export const apiClient = axios.create({
  baseURL: '/api/v1',
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  if (inMemoryAccessToken && config.headers) {
    config.headers.Authorization = `Bearer ${inMemoryAccessToken}`;
  }
  return config;
});

let refreshPromise: Promise<string | null> | null = null;

apiClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiErrorResponse>) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & { _retry?: boolean };

    if (
      error.response?.status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      !originalRequest.url?.includes('/auth/login') &&
      !originalRequest.url?.includes('/auth/refresh') &&
      !originalRequest.url?.includes('/auth/register')
    ) {
      originalRequest._retry = true;
      try {
        if (!refreshPromise) {
          refreshPromise = axios
            .post<TokenResponse>('/api/v1/auth/refresh', {}, { withCredentials: true })
            .then((res) => {
              setAccessToken(res.data.accessToken);
              return res.data.accessToken;
            })
            .catch(() => {
              setAccessToken(null);
              if (onAuthFailure) onAuthFailure();
              return null;
            })
            .finally(() => {
              refreshPromise = null;
            });
        }
        const newToken = await refreshPromise;
        if (newToken && originalRequest.headers) {
          originalRequest.headers.Authorization = `Bearer ${newToken}`;
          return apiClient(originalRequest);
        }
      } catch {
        // Fall through to normalized error
      }
    }

    return Promise.reject(error);
  }
);

export function extractApiError(err: unknown): { message: string; requestId?: string; status?: number } {
  if (axios.isAxiosError<ApiErrorResponse>(err)) {
    const data = err.response?.data;
    const status = err.response?.status;
    if (status === 429) {
      const retry = err.response?.headers?.['retry-after'] ?? '60';
      return {
        message: `Rate limit exceeded. Retry in ${retry} seconds.`,
        requestId: data?.requestId,
        status,
      };
    }
    if (data?.details?.length) {
      return {
        message: data.details.map((d) => `${d.field}: ${d.message}`).join('; '),
        requestId: data.requestId,
        status,
      };
    }
    return {
      message: data?.message || err.message || 'Request failed',
      requestId: data?.requestId,
      status,
    };
  }
  return { message: err instanceof Error ? err.message : 'Unexpected error' };
}
