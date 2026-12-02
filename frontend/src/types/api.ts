export type UserRole = 'USER' | 'STAFF' | 'ADMIN';

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  sort: string;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  requestId?: string;
  details?: Array<{ field: string; message: string }>;
}

export interface UserProfile {
  id: number;
  username: string;
  role: UserRole;
  subscriberId: number | null;
  enabled: boolean;
  createdAt: string;
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserProfile;
}

export interface PlanDto {
  id: number;
  code: string;
  name: string;
  price: number;
  effectivePrice: number;
  validityDays: number;
  dataQuotaGb: number;
  speedMbps: number;
  fupSpeedMbps: number;
  ottBenefits: string | null;
  active: boolean;
  version: number;
  createdAt: string;
}

export interface PlanComparisonItem {
  id: number;
  code: string;
  name: string;
  effectivePrice: number;
  validityDays: number;
  dataQuotaGb: number;
  speedMbps: number;
  fupSpeedMbps: number;
  ottBenefits: string | null;
  costPerGb: number;
  costPerDay: number;
}

export interface PlanComparisonResponse {
  circleCode: string;
  plans: PlanComparisonItem[];
}

export interface CircleDto {
  id: number;
  code: string;
  name: string;
  state: string;
  createdAt: string;
}

export interface TowerDto {
  id: number;
  towerCode: string;
  circleCode: string;
  lat: number | null;
  lng: number | null;
  status: string;
  createdAt: string;
}

export interface UnmatchedTowerSummary {
  rawTowerCode: string;
  usageRecordCount: number;
  complaintCount: number;
  totalCount: number;
}

export interface SubscriberDto {
  id: number;
  accountNumber: string;
  fullName: string;
  mobile: string;
  email: string | null;
  circleCode: string;
  circleName: string;
  activePlanId: number | null;
  activePlanName: string | null;
  status: string;
  createdAt: string;
}

export interface PlanChangeDto {
  id: number;
  fromPlanId: number | null;
  fromPlanName: string | null;
  toPlanId: number;
  toPlanName: string;
  changedAt: string;
}

export interface RechargeDto {
  id: number;
  subscriberId: number;
  subscriberAccount: string;
  planId: number;
  planName: string;
  circleCode: string;
  circleInferred: boolean;
  amount: number;
  status: string;
  paymentRef: string;
  createdAt: string;
}

export interface UsageRecordDto {
  id: number;
  subscriberId: number;
  towerCode: string | null;
  rawTowerCode: string | null;
  usageDate: string;
  dataUsedMb: number;
  sessionCount: number;
}

export interface UsageSummaryResponse {
  subscriberId: number;
  startDate: string;
  endDate: string;
  totalDataMb: number;
  averageDailyMb: number;
  peakDate: string | null;
  peakDateMb: number;
  totalSessions: number;
  records: UsageRecordDto[];
}

export interface ComplaintDto {
  id: number;
  subscriberId: number;
  subscriberName: string;
  towerCode: string | null;
  rawTowerCode: string | null;
  category: string;
  description: string;
  status: string;
  source: string;
  dedupeKey: string;
  parentComplaintId: number | null;
  duplicateOf: number | null;
  resolutionNote: string | null;
  version: number;
  createdAt: string;
  updatedAt: string;
  linkedDuplicates: ComplaintDto[];
}

export interface DashboardStats {
  totalSubscribers: number;
  activePlans: number;
  totalRecharges: number;
  openComplaints: number;
  duplicateComplaints: number;
}

export interface AuditLogDto {
  id: number;
  entityType: string;
  entityId: number | null;
  action: string;
  actor: string;
  detail: string | null;
  createdAt: string;
}
