import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { getHomePathByRole, useAuthStore } from '@/features/auth/store/authStore';
import type { UserRole } from '@/features/auth/types/auth.types';

interface RoleGuardProps {
  allowedRoles: UserRole[];
}

export function RoleGuard({ allowedRoles }: RoleGuardProps) {
  const location = useLocation();
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const user = useAuthStore((s) => s.user);

  if (!isAuthenticated || !user) {
    return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  }

  if (!allowedRoles.includes(user.role)) {
    return <Navigate to="/403" state={{ fallbackPath: getHomePathByRole(user.role) }} replace />;
  }

  return <Outlet />;
}
