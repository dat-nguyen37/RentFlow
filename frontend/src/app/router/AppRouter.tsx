import { Navigate, Route, Routes } from 'react-router-dom';
import { GuestGuard } from '@/app/guards/GuestGuard';
import { RoleGuard } from '@/app/guards/RoleGuard';
import { LoginPage } from '@/features/auth/pages/LoginPage';
import { RegisterOwnerPage } from '@/features/auth/pages/RegisterOwnerPage';
import { BillingPage } from '@/features/billing/pages/BillingPage';
import { BuildingsPage } from '@/features/buildings/pages/BuildingsPage';
import { ContractsPage } from '@/features/contracts/pages/ContractsPage';
import { TenantContractsPage } from '@/features/contracts/pages/TenantContractsPage';
import { LandlordDashboardPage } from '@/features/dashboard/pages/LandlordDashboardPage';
import { ExpensesPage } from '@/features/expenses/pages/ExpensesPage';
import { BookingsManagePage } from '@/features/marketplace/pages/BookingsManagePage';
import { MarketplaceHomePage } from '@/features/marketplace/pages/MarketplaceHomePage';
import { PublicRoomDetailPage } from '@/features/marketplace/pages/PublicRoomDetailPage';
import { RoomsMapPage } from '@/features/rooms/pages/RoomsMapPage';
import { TenantHomePage } from '@/features/tenant-portal/pages/TenantHomePage';
import { LandlordLayout } from '@/layouts/LandlordLayout';
import { PublicLayout } from '@/layouts/PublicLayout';
import { TenantLayout } from '@/layouts/TenantLayout';
import { ComingSoonPage } from '@/shared/pages/ComingSoonPage';
import { ForbiddenPage } from '@/shared/pages/ForbiddenPage';
import { NotFoundPage } from '@/shared/pages/NotFoundPage';

export function AppRouter() {
  return (
    <Routes>
      {/* Public Marketplace & Auth Routes */}
      <Route element={<PublicLayout />}>
        <Route index element={<MarketplaceHomePage />} />
        <Route path="/rooms/:roomId" element={<PublicRoomDetailPage />} />
        <Route element={<GuestGuard />}>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterOwnerPage />} />
        </Route>
        <Route path="/403" element={<ForbiddenPage />} />
      </Route>

      {/* Landlord & Manager Portal (/manage/*) */}
      <Route element={<RoleGuard allowedRoles={['OWNER', 'MANAGER']} />}>
        <Route path="/manage" element={<LandlordLayout />}>
          <Route index element={<Navigate to="/manage/dashboard" replace />} />
          <Route path="dashboard" element={<LandlordDashboardPage />} />
          <Route path="buildings" element={<BuildingsPage />} />
          <Route path="rooms" element={<RoomsMapPage />} />
          <Route path="bookings" element={<BookingsManagePage />} />
          <Route path="contracts" element={<ContractsPage />} />
          <Route path="billing" element={<BillingPage />} />
          <Route path="expenses" element={<ExpensesPage />} />
          <Route path="maintenance" element={<ComingSoonPage title="Yêu cầu Sửa chữa & Bảo trì" phase="Phase 6" />} />
        </Route>
      </Route>

      {/* Tenant Portal (/tenant/* - Mobile-First) */}
      <Route element={<RoleGuard allowedRoles={['TENANT']} />}>
        <Route path="/tenant" element={<TenantLayout />}>
          <Route index element={<Navigate to="/tenant/home" replace />} />
          <Route path="home" element={<TenantHomePage />} />
          <Route path="invoices" element={<ComingSoonPage title="Hóa đơn & Thanh toán VietQR" phase="Phase 6" />} />
          <Route path="contracts" element={<TenantContractsPage />} />
          <Route path="maintenance" element={<ComingSoonPage title="Gửi yêu cầu sửa chữa" phase="Phase 6" />} />
        </Route>
      </Route>

      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
