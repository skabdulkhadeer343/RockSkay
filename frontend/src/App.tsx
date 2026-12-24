import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { AppShell } from './components/layout/AppShell';
import { ProtectedRoute } from './components/layout/ProtectedRoute';
import { LoginPage } from './pages/auth/LoginPage';
import { RegisterPage } from './pages/auth/RegisterPage';
import { VerifyEmailPage } from './pages/auth/VerifyEmailPage';
import { ForgotPasswordPage } from './pages/auth/ForgotPasswordPage';
import { FeedPage } from './pages/feed/FeedPage';
import { NetworkPage } from './pages/network/NetworkPage';
import { ProfilePage } from './pages/profile/ProfilePage';
import { JobsPage } from './pages/jobs/JobsPage';
import { ApplicationsPage } from './pages/jobs/ApplicationsPage';
import { CompaniesPage } from './pages/company/CompaniesPage';
import { CompanyWorkspacePage } from './pages/company/CompanyWorkspacePage';
import { SettingsPage } from './pages/settings/SettingsPage';
import { OnboardingPage } from './pages/onboarding/OnboardingPage';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
});

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <ToastProvider>
        <AuthProvider>
          <BrowserRouter>
            <Routes>
              {/* Public auth routes */}
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/verify-email" element={<VerifyEmailPage />} />
              <Route path="/forgot-password" element={<ForgotPasswordPage />} />

              {/* Protected app shell */}
              <Route element={<ProtectedRoute />}>
                <Route path="/onboarding" element={<OnboardingPage />} />
                <Route element={<AppShell />}>
                  <Route path="/feed" element={<FeedPage />} />
                  <Route path="/jobs" element={<JobsPage />} />
                  <Route path="/applications" element={<ApplicationsPage />} />
                  <Route path="/network" element={<NetworkPage />} />
                  <Route path="/companies" element={<CompaniesPage />} />
                  <Route path="/companies/:companyId" element={<CompanyWorkspacePage />} />
                  <Route path="/profile/me" element={<ProfilePage />} />
                  <Route path="/settings" element={<SettingsPage />} />
                </Route>
              </Route>

              <Route path="*" element={<Navigate to="/feed" replace />} />
            </Routes>
          </BrowserRouter>
        </AuthProvider>
      </ToastProvider>
    </QueryClientProvider>
  );
}
