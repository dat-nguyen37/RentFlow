import AccountBalanceWalletRoundedIcon from '@mui/icons-material/AccountBalanceWalletRounded';
import ApartmentRoundedIcon from '@mui/icons-material/ApartmentRounded';
import BuildRoundedIcon from '@mui/icons-material/BuildRounded';
import DashboardRoundedIcon from '@mui/icons-material/DashboardRounded';
import DescriptionRoundedIcon from '@mui/icons-material/DescriptionRounded';
import EventAvailableRoundedIcon from '@mui/icons-material/EventAvailableRounded';
import LogoutRoundedIcon from '@mui/icons-material/LogoutRounded';
import MeetingRoomRoundedIcon from '@mui/icons-material/MeetingRoomRounded';
import MenuRoundedIcon from '@mui/icons-material/MenuRounded';
import ReceiptLongRoundedIcon from '@mui/icons-material/ReceiptLongRounded';
import {
  AppBar,
  Avatar,
  Box,
  Chip,
  Divider,
  Drawer,
  IconButton,
  List,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Stack,
  Toolbar,
  Typography,
} from '@mui/material';
import { useState, type ReactNode } from 'react';
import { Link as RouterLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useLogoutMutation } from '@/features/auth/hooks/useAuth';
import { useAuthStore } from '@/features/auth/store/authStore';
import { PageTransition } from '@/shared/components/PageTransition';
import { USER_ROLE_LABELS } from '@/shared/constants/statusMaps';

const DRAWER_WIDTH = 264;

interface NavItem {
  label: string;
  path: string;
  icon: ReactNode;
  badge?: string;
}

const LANDLORD_NAV_ITEMS: NavItem[] = [
  { label: 'Tổng quan', path: '/manage/dashboard', icon: <DashboardRoundedIcon fontSize="small" /> },
  { label: 'Khu trọ & Tòa nhà', path: '/manage/buildings', icon: <ApartmentRoundedIcon fontSize="small" /> },
  { label: 'Sơ đồ phòng', path: '/manage/rooms', icon: <MeetingRoomRoundedIcon fontSize="small" /> },
  { label: 'Lịch xem & Giữ chỗ', path: '/manage/bookings', icon: <EventAvailableRoundedIcon fontSize="small" /> },
  { label: 'Hợp đồng điện tử', path: '/manage/contracts', icon: <DescriptionRoundedIcon fontSize="small" /> },
  { label: 'Điện nước & Hóa đơn', path: '/manage/billing', icon: <ReceiptLongRoundedIcon fontSize="small" /> },
  { label: 'Thu - Chi vận hành', path: '/manage/expenses', icon: <AccountBalanceWalletRoundedIcon fontSize="small" /> },
  { label: 'Sự cố & Bảo trì', path: '/manage/maintenance', icon: <BuildRoundedIcon fontSize="small" /> },
];

export function LandlordLayout() {
  const [mobileOpen, setMobileOpen] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();
  const user = useAuthStore((s) => s.user);
  const logoutMutation = useLogoutMutation();

  const handleLogout = async () => {
    await logoutMutation.mutateAsync();
    navigate('/login', { replace: true });
  };

  const drawerContent = (
    <Box className="h-full flex flex-col bg-slate-900 text-slate-100">
      <Box className="px-5 py-4 flex items-center gap-3">
        <Box className="w-9 h-9 rounded-xl bg-emerald-500 text-white flex items-center justify-center">
          <ApartmentRoundedIcon fontSize="small" />
        </Box>
        <Box>
          <Typography variant="subtitle1" fontWeight={700} color="white" lineHeight={1.1}>
            RentFlow
          </Typography>
          <Typography variant="caption" sx={{ color: 'rgba(226,232,240,0.72)' }}>
            Cổng Chủ trọ &amp; Quản lý
          </Typography>
        </Box>
      </Box>

      <Divider sx={{ borderColor: 'rgba(255,255,255,0.08)' }} />

      <List className="flex-1 px-3 py-3 space-y-1">
        {LANDLORD_NAV_ITEMS.map((item) => {
          const active = location.pathname.startsWith(item.path);
          return (
            <ListItemButton
              key={item.path}
              component={RouterLink}
              to={item.path}
              onClick={() => setMobileOpen(false)}
              sx={{
                borderRadius: 2.5,
                color: active ? '#ffffff' : 'rgba(226,232,240,0.78)',
                bgcolor: active ? 'rgba(16, 185, 129, 0.24)' : 'transparent',
                boxShadow: active ? 'inset 3px 0 0 #34d399' : 'none',
                '&:hover': {
                  bgcolor: active ? 'rgba(16, 185, 129, 0.3)' : 'rgba(255,255,255,0.07)',
                  transform: 'translateX(3px)',
                },
              }}
            >
              <ListItemIcon sx={{ minWidth: 36, color: active ? '#34d399' : 'inherit' }}>
                {item.icon}
              </ListItemIcon>
              <ListItemText
                primary={item.label}
                primaryTypographyProps={{ fontSize: 14, fontWeight: active ? 600 : 500 }}
              />
              {item.badge && (
                <Chip
                  label={item.badge}
                  size="small"
                  sx={{
                    height: 20,
                    fontSize: 10,
                    bgcolor: 'rgba(255,255,255,0.1)',
                    color: 'rgba(226,232,240,0.8)',
                  }}
                />
              )}
            </ListItemButton>
          );
        })}
      </List>

      <Divider sx={{ borderColor: 'rgba(255,255,255,0.08)' }} />

      <Box className="p-3">
        <ListItemButton
          onClick={handleLogout}
          disabled={logoutMutation.isPending}
          sx={{
            borderRadius: 2,
            color: '#fca5a5',
            '&:hover': { bgcolor: 'rgba(239,68,68,0.12)' },
          }}
        >
          <ListItemIcon sx={{ minWidth: 36, color: 'inherit' }}>
            <LogoutRoundedIcon fontSize="small" />
          </ListItemIcon>
          <ListItemText primary="Đăng xuất" primaryTypographyProps={{ fontSize: 14, fontWeight: 500 }} />
        </ListItemButton>
      </Box>
    </Box>
  );

  return (
    <Box className="min-h-screen flex bg-slate-50">
      <Box component="nav" sx={{ width: { md: DRAWER_WIDTH }, flexShrink: { md: 0 } }}>
        <Drawer
          variant="temporary"
          open={mobileOpen}
          onClose={() => setMobileOpen(false)}
          ModalProps={{ keepMounted: true }}
          sx={{
            display: { xs: 'block', md: 'none' },
            '& .MuiDrawer-paper': { width: DRAWER_WIDTH, boxSizing: 'border-box', border: 'none' },
          }}
        >
          {drawerContent}
        </Drawer>
        <Drawer
          variant="permanent"
          open
          sx={{
            display: { xs: 'none', md: 'block' },
            '& .MuiDrawer-paper': { width: DRAWER_WIDTH, boxSizing: 'border-box', border: 'none' },
          }}
        >
          {drawerContent}
        </Drawer>
      </Box>

      <Box className="flex-1 flex flex-col min-w-0">
        <AppBar
          position="sticky"
          elevation={0}
          sx={{
            bgcolor: 'white',
            color: 'text.primary',
            borderBottom: '1px solid',
            borderColor: 'divider',
          }}
        >
          <Toolbar className="flex justify-between gap-2">
            <Stack direction="row" alignItems="center" spacing={1}>
              <IconButton
                edge="start"
                onClick={() => setMobileOpen(true)}
                sx={{ display: { md: 'none' } }}
                aria-label="Mở menu điều hướng"
              >
                <MenuRoundedIcon />
              </IconButton>
              <Typography variant="subtitle1" fontWeight={600}>
                Khu vực Vận hành Nhà trọ
              </Typography>
            </Stack>

            {user && (
              <Stack direction="row" alignItems="center" spacing={1.5}>
                <Box className="text-right hidden sm:block">
                  <Typography variant="body2" fontWeight={600} lineHeight={1.2}>
                    {user.fullName}
                  </Typography>
                  <Typography variant="caption" color="text.secondary">
                    {USER_ROLE_LABELS[user.role] ?? user.role}
                  </Typography>
                </Box>
                <Avatar sx={{ width: 34, height: 34, bgcolor: 'primary.main', fontSize: 14 }}>
                  {user.fullName.charAt(0).toUpperCase()}
                </Avatar>
              </Stack>
            )}
          </Toolbar>
        </AppBar>

        <Box component="main" className="flex-1 p-4 sm:p-6">
          <PageTransition>
            <Outlet />
          </PageTransition>
        </Box>
      </Box>
    </Box>
  );
}
