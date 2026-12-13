import BuildRoundedIcon from '@mui/icons-material/BuildRounded';
import DescriptionRoundedIcon from '@mui/icons-material/DescriptionRounded';
import HomeRoundedIcon from '@mui/icons-material/HomeRounded';
import LogoutRoundedIcon from '@mui/icons-material/LogoutRounded';
import ReceiptLongRoundedIcon from '@mui/icons-material/ReceiptLongRounded';
import {
  AppBar,
  Avatar,
  BottomNavigation,
  BottomNavigationAction,
  Box,
  Container,
  IconButton,
  Paper,
  Stack,
  Toolbar,
  Tooltip,
  Typography,
} from '@mui/material';
import { Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useLogoutMutation } from '@/features/auth/hooks/useAuth';
import { useAuthStore } from '@/features/auth/store/authStore';
import { PageTransition } from '@/shared/components/PageTransition';

const TENANT_TABS = [
  { label: 'Trang chủ', path: '/tenant/home', icon: <HomeRoundedIcon /> },
  { label: 'Hóa đơn', path: '/tenant/invoices', icon: <ReceiptLongRoundedIcon /> },
  { label: 'Hợp đồng', path: '/tenant/contracts', icon: <DescriptionRoundedIcon /> },
  { label: 'Sửa chữa', path: '/tenant/maintenance', icon: <BuildRoundedIcon /> },
];

export function TenantLayout() {
  const location = useLocation();
  const navigate = useNavigate();
  const user = useAuthStore((s) => s.user);
  const logoutMutation = useLogoutMutation();

  const currentTabIndex = Math.max(
    0,
    TENANT_TABS.findIndex((tab) => location.pathname.startsWith(tab.path)),
  );

  const handleLogout = async () => {
    await logoutMutation.mutateAsync();
    navigate('/login', { replace: true });
  };

  return (
    <Box className="min-h-screen flex flex-col bg-slate-50 pb-20">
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
        <Container maxWidth="sm">
          <Toolbar disableGutters className="flex justify-between">
            <Stack direction="row" alignItems="center" spacing={1.25}>
              <Avatar sx={{ width: 34, height: 34, bgcolor: 'primary.main', fontSize: 14 }}>
                {user?.fullName?.charAt(0).toUpperCase() ?? 'K'}
              </Avatar>
              <Box>
                <Typography variant="subtitle2" fontWeight={700} lineHeight={1.1}>
                  {user?.fullName ?? 'Khách thuê'}
                </Typography>
                <Typography variant="caption" color="text.secondary">
                  Cổng Khách thuê RentFlow
                </Typography>
              </Box>
            </Stack>

            <Tooltip title="Đăng xuất">
              <IconButton onClick={handleLogout} disabled={logoutMutation.isPending} color="error" size="small">
                <LogoutRoundedIcon fontSize="small" />
              </IconButton>
            </Tooltip>
          </Toolbar>
        </Container>
      </AppBar>

      <Container maxWidth="sm" component="main" className="flex-1 py-4">
        <PageTransition>
          <Outlet />
        </PageTransition>
      </Container>

      <Paper
        elevation={4}
        sx={{
          position: 'fixed',
          bottom: 0,
          left: 0,
          right: 0,
          borderTop: '1px solid',
          borderColor: 'divider',
          zIndex: 1100,
        }}
      >
        <Container maxWidth="sm" disableGutters>
          <BottomNavigation
            showLabels
            value={currentTabIndex}
            onChange={(_event, newValue: number) => {
              const target = TENANT_TABS[newValue];
              if (target) {
                navigate(target.path);
              }
            }}
          >
            {TENANT_TABS.map((tab) => (
              <BottomNavigationAction key={tab.path} label={tab.label} icon={tab.icon} />
            ))}
          </BottomNavigation>
        </Container>
      </Paper>
    </Box>
  );
}
