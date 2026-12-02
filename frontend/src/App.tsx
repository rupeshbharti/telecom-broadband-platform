import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { ErrorBoundary } from './components/common/ErrorBoundary';
import { ProtectedRoute } from './routes/ProtectedRoute';
import { AppLayout } from './layouts/AppLayout';
import { LoginPage } from './pages/LoginPage';
import { RegisterPage } from './pages/RegisterPage';
import { ForbiddenPage, NotFoundPage } from './pages/ErrorPages';
import { SubscriberDashboardPage } from './pages/subscriber/SubscriberDashboardPage';
import { PlanCatalogPage } from './pages/subscriber/PlanCatalogPage';
import { PlanComparePage } from './pages/subscriber/PlanComparePage';
import { RechargePage } from './pages/subscriber/RechargePage';
import { UsageAnalyticsPage } from './pages/subscriber/UsageAnalyticsPage';
import { SubscriberComplaintsPage } from './pages/subscriber/SubscriberComplaintsPage';
import { StaffDashboardPage } from './pages/staff/StaffDashboardPage';
import { StaffSubscribersPage, StaffSubscriberDetailPage } from './pages/staff/StaffSubscribersPage';
import { StaffComplaintsPage, StaffComplaintDetailPage } from './pages/staff/StaffComplaintsPage';
import { StaffRechargesPage } from './pages/staff/StaffRechargesPage';
import { AdminPlansPage } from './pages/admin/AdminPlansPage';
import { AdminCirclesTowersPage } from './pages/admin/AdminCirclesTowersPage';
import { AdminUsersPage } from './pages/admin/AdminUsersPage';
import { AdminDataQualityPage } from './pages/admin/AdminDataQualityPage';

export default function App() {
  return (
    <ErrorBoundary>
      <ToastProvider>
        <AuthProvider>
          <BrowserRouter>
            <Routes>
              {/* Public Auth Routes */}
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/403" element={<ForbiddenPage />} />

              {/* Subscriber (USER) Routes */}
              <Route element={<ProtectedRoute allowedRoles={['USER']} />}>
                <Route element={<AppLayout />}>
                  <Route path="/" element={<SubscriberDashboardPage />} />
                  <Route path="/plans" element={<PlanCatalogPage />} />
                  <Route path="/plans/compare" element={<PlanComparePage />} />
                  <Route path="/recharge" element={<RechargePage />} />
                  <Route path="/usage" element={<UsageAnalyticsPage />} />
                  <Route path="/complaints" element={<SubscriberComplaintsPage />} />
                  <Route path="/complaints/new" element={<SubscriberComplaintsPage defaultNew />} />
                </Route>
              </Route>

              {/* Staff & Admin Operations Routes */}
              <Route element={<ProtectedRoute allowedRoles={['STAFF', 'ADMIN']} />}>
                <Route element={<AppLayout />}>
                  <Route path="/staff" element={<StaffDashboardPage />} />
                  <Route path="/staff/subscribers" element={<StaffSubscribersPage />} />
                  <Route path="/staff/subscribers/:id" element={<StaffSubscriberDetailPage />} />
                  <Route path="/staff/complaints" element={<StaffComplaintsPage />} />
                  <Route path="/staff/complaints/:id" element={<StaffComplaintDetailPage />} />
                  <Route path="/staff/recharges" element={<StaffRechargesPage />} />
                </Route>
              </Route>

              {/* Admin-Only Routes */}
              <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
                <Route element={<AppLayout />}>
                  <Route path="/admin/plans" element={<AdminPlansPage />} />
                  <Route path="/admin/circles" element={<AdminCirclesTowersPage />} />
                  <Route path="/admin/towers" element={<AdminCirclesTowersPage />} />
                  <Route path="/admin/users" element={<AdminUsersPage />} />
                  <Route path="/admin/data-quality" element={<AdminDataQualityPage />} />
                </Route>
              </Route>

              <Route path="*" element={<NotFoundPage />} />
            </Routes>
          </BrowserRouter>
        </AuthProvider>
      </ToastProvider>
    </ErrorBoundary>
  );
}
