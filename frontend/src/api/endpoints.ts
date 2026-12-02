import { apiClient } from './client';
import {
  AuditLogDto,
  CircleDto,
  ComplaintDto,
  DashboardStats,
  PagedResponse,
  PlanChangeDto,
  PlanComparisonResponse,
  PlanDto,
  RechargeDto,
  SubscriberDto,
  TokenResponse,
  TowerDto,
  UnmatchedTowerSummary,
  UsageSummaryResponse,
  UserProfile,
} from '../types/api';

export const authApi = {
  login: (username: string, password: string) =>
    apiClient.post<TokenResponse>('/auth/login', { username, password }).then((r) => r.data),
  register: (payload: {
    username: string;
    password: string;
    fullName: string;
    mobile: string;
    email?: string;
    circleCode: string;
  }) => apiClient.post<TokenResponse>('/auth/register', payload).then((r) => r.data),
  refresh: () => apiClient.post<TokenResponse>('/auth/refresh', {}).then((r) => r.data),
  logout: () => apiClient.post('/auth/logout', {}),
  me: () => apiClient.get<UserProfile>('/auth/me').then((r) => r.data),
};

export const plansApi = {
  list: (params: Record<string, string | number | boolean | undefined>) =>
    apiClient.get<PagedResponse<PlanDto>>('/plans', { params }).then((r) => r.data),
  get: (id: number, circle?: string) =>
    apiClient.get<PlanDto>(`/plans/${id}`, { params: { circle } }).then((r) => r.data),
  compare: (ids: number[], circle?: string) =>
    apiClient
      .get<PlanComparisonResponse>('/plans/compare', { params: { ids: ids.join(','), circle } })
      .then((r) => r.data),
  create: (payload: Partial<PlanDto>) => apiClient.post<PlanDto>('/plans', payload).then((r) => r.data),
  update: (id: number, payload: Partial<PlanDto>) =>
    apiClient.put<PlanDto>(`/plans/${id}`, payload).then((r) => r.data),
  remove: (id: number) => apiClient.delete(`/plans/${id}`),
};

export const circlesApi = {
  list: () => apiClient.get<CircleDto[]>('/circles').then((r) => r.data),
  create: (payload: { code: string; name: string; state: string }) =>
    apiClient.post<CircleDto>('/circles', payload).then((r) => r.data),
  update: (id: number, payload: { code: string; name: string; state: string }) =>
    apiClient.put<CircleDto>(`/circles/${id}`, payload).then((r) => r.data),
  remove: (id: number) => apiClient.delete(`/circles/${id}`),
};

export const towersApi = {
  list: (params: Record<string, string | number | undefined>) =>
    apiClient.get<PagedResponse<TowerDto>>('/towers', { params }).then((r) => r.data),
  create: (payload: { towerCode: string; circleCode: string; lat?: number; lng?: number; status?: string }) =>
    apiClient.post<TowerDto>('/towers', payload).then((r) => r.data),
  update: (id: number, payload: { towerCode: string; circleCode: string; lat?: number; lng?: number; status?: string }) =>
    apiClient.put<TowerDto>(`/towers/${id}`, payload).then((r) => r.data),
  unmatched: () => apiClient.get<UnmatchedTowerSummary[]>('/admin/data-quality/unmatched-towers').then((r) => r.data),
  mapUnmatched: (rawCode: string, towerId: number) =>
    apiClient
      .post(`/admin/data-quality/unmatched-towers/${encodeURIComponent(rawCode)}/map`, null, { params: { towerId } })
      .then((r) => r.data),
};

export const subscribersApi = {
  me: () => apiClient.get<SubscriberDto>('/subscribers/me').then((r) => r.data),
  search: (params: Record<string, string | number | undefined>) =>
    apiClient.get<PagedResponse<SubscriberDto>>('/subscribers', { params }).then((r) => r.data),
  get: (id: number) => apiClient.get<SubscriberDto>(`/subscribers/${id}`).then((r) => r.data),
  planHistory: (id: number) =>
    apiClient.get<PagedResponse<PlanChangeDto>>(`/subscribers/${id}/plan-history`).then((r) => r.data),
};

export const rechargesApi = {
  initiate: (
    payload: { subscriberId: number; planId: number; circleCode?: string; simulateFailure?: boolean },
    idempotencyKey: string
  ) =>
    apiClient
      .post<RechargeDto>('/recharges', payload, { headers: { 'Idempotency-Key': idempotencyKey } })
      .then((r) => r.data),
  myHistory: (params?: { page?: number; size?: number }) =>
    apiClient.get<PagedResponse<RechargeDto>>('/recharges/me', { params }).then((r) => r.data),
  list: (params: Record<string, string | number | undefined>) =>
    apiClient.get<PagedResponse<RechargeDto>>('/recharges', { params }).then((r) => r.data),
};

export const usageApi = {
  me: (params?: { startDate?: string; endDate?: string }) =>
    apiClient.get<UsageSummaryResponse>('/usage/me', { params }).then((r) => r.data),
  bySubscriber: (id: number, params?: { startDate?: string; endDate?: string }) =>
    apiClient.get<UsageSummaryResponse>(`/subscribers/${id}/usage`, { params }).then((r) => r.data),
};

export const complaintsApi = {
  create: (payload: { subscriberId: number; towerCode?: string; category: string; description: string; source?: string }) =>
    apiClient.post<ComplaintDto>('/complaints', payload).then((r) => r.data),
  myList: (params?: { page?: number; size?: number }) =>
    apiClient.get<PagedResponse<ComplaintDto>>('/complaints/me', { params }).then((r) => r.data),
  search: (params: Record<string, string | number | undefined>) =>
    apiClient.get<PagedResponse<ComplaintDto>>('/complaints', { params }).then((r) => r.data),
  detail: (id: number) => apiClient.get<ComplaintDto>(`/complaints/${id}`).then((r) => r.data),
  updateStatus: (id: number, payload: { status: string; resolutionNote: string; version: number }) =>
    apiClient.patch<ComplaintDto>(`/complaints/${id}/status`, payload).then((r) => r.data),
  merge: (id: number, payload: { parentComplaintId: number; note?: string }) =>
    apiClient.post<ComplaintDto>(`/complaints/${id}/merge`, payload).then((r) => r.data),
};

export const adminApi = {
  stats: () => apiClient.get<DashboardStats>('/admin/stats').then((r) => r.data),
  auditLogs: (params?: { page?: number; size?: number }) =>
    apiClient.get<PagedResponse<AuditLogDto>>('/admin/audit-logs', { params }).then((r) => r.data),
  listUsers: (params?: { page?: number; size?: number }) =>
    apiClient.get<PagedResponse<UserProfile>>('/admin/users', { params }).then((r) => r.data),
  createUser: (payload: { username: string; password: string; role: string; subscriberId?: number | null }) =>
    apiClient.post<UserProfile>('/admin/users', payload).then((r) => r.data),
  updateUser: (id: number, payload: { role: string; enabled: boolean }) =>
    apiClient.put<UserProfile>(`/admin/users/${id}`, payload).then((r) => r.data),
};
