import { Navigate, Outlet } from 'react-router-dom';
import { getHomePathByRole, useAuthStore } from '@/features/auth/store/authStore';

export function GuestGuard() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const user = useAuthStore((s) => s.user);

  if (isAuthenticated && user) {
    return <Navigate to={getHomePathByRole(user.role)} replace />;
  }

  return <Outlet />;
}
