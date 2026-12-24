import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { profileApi } from '../../api/profile';
import { useAuth } from '../../context/AuthContext';
import { Spinner } from '../ui/Feedback';

export function ProtectedRoute() {
  const { isAuthenticated } = useAuth();
  const location = useLocation();

  const meQuery = useQuery({
    queryKey: ['profile-me'],
    queryFn: profileApi.getMe,
    enabled: isAuthenticated,
    staleTime: 60_000,
  });

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  if (meQuery.isLoading) {
    return (
      <div className="flex min-h-screen flex-col items-center justify-center bg-slate-50">
        <img
          src="/assets/rockskay-logo.png"
          alt="RockSkay"
          className="mb-4 h-14 w-auto object-contain"
        />
        <Spinner />
      </div>
    );
  }

  const profile = meQuery.data;
  const needsOnboarding =
    profile != null &&
    profile.onboardingStatus !== 'COMPLETED' &&
    (!profile.headline?.trim() || !profile.location?.trim());

  const onOnboardingRoute = location.pathname === '/onboarding';

  if (needsOnboarding && !onOnboardingRoute) {
    return <Navigate to="/onboarding" replace />;
  }

  if (!needsOnboarding && onOnboardingRoute && profile != null) {
    return <Navigate to="/feed" replace />;
  }

  return <Outlet />;
}
