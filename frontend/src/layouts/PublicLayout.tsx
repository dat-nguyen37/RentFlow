import ApartmentRoundedIcon from '@mui/icons-material/ApartmentRounded';
import LoginRoundedIcon from '@mui/icons-material/LoginRounded';
import PersonAddAlt1RoundedIcon from '@mui/icons-material/PersonAddAlt1Rounded';
import SpaceDashboardRoundedIcon from '@mui/icons-material/SpaceDashboardRounded';
import { AppBar, Box, Button, Container, Stack, Toolbar, Typography } from '@mui/material';
import { Link as RouterLink, Outlet } from 'react-router-dom';
import { getHomePathByRole, useAuthStore } from '@/features/auth/store/authStore';
import { PageTransition } from '@/shared/components/PageTransition';

export function PublicLayout() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const user = useAuthStore((s) => s.user);

  return (
    <Box className="min-h-screen flex flex-col bg-slate-50">
      <AppBar
        position="sticky"
        elevation={0}
        sx={{
          bgcolor: 'rgba(255,255,255,0.92)',
          backdropFilter: 'blur(8px)',
          borderBottom: '1px solid',
          borderColor: 'divider',
          color: 'text.primary',
        }}
      >
        <Container maxWidth="lg">
          <Toolbar disableGutters className="flex justify-between gap-3">
            <Stack
              direction="row"
              alignItems="center"
              spacing={1.25}
              component={RouterLink}
              to="/"
              sx={{ textDecoration: 'none', color: 'inherit' }}
            >
              <Box className="w-9 h-9 rounded-xl bg-emerald-600 text-white flex items-center justify-center shadow-sm">
                <ApartmentRoundedIcon fontSize="small" />
              </Box>
              <Box>
                <Typography variant="subtitle1" fontWeight={700} lineHeight={1.1}>
                  RentFlow
                </Typography>
                <Typography variant="caption" color="text.secondary" className="hidden sm:block">
                  Tìm phòng trọ &amp; Căn hộ dịch vụ
                </Typography>
              </Box>
            </Stack>

            <Stack direction="row" spacing={1.5} alignItems="center">
              {isAuthenticated && user ? (
                <Button
                  component={RouterLink}
                  to={getHomePathByRole(user.role)}
                  variant="contained"
                  startIcon={<SpaceDashboardRoundedIcon />}
                  size="small"
                >
                  Vào cổng quản lý
                </Button>
              ) : (
                <>
                  <Button
                    component={RouterLink}
                    to="/login"
                    variant="text"
                    color="inherit"
                    startIcon={<LoginRoundedIcon />}
                    size="small"
                  >
                    Đăng nhập
                  </Button>
                  <Button
                    component={RouterLink}
                    to="/register"
                    variant="contained"
                    startIcon={<PersonAddAlt1RoundedIcon />}
                    size="small"
                  >
                    Đăng ký Chủ trọ
                  </Button>
                </>
              )}
            </Stack>
          </Toolbar>
        </Container>
      </AppBar>

      <Box component="main" className="flex-1">
        <PageTransition>
          <Outlet />
        </PageTransition>
      </Box>

      <Box component="footer" className="border-t border-slate-200 bg-white py-6 mt-12">
        <Container maxWidth="lg">
          <Stack
            direction={{ xs: 'column', sm: 'row' }}
            justifyContent="space-between"
            alignItems={{ xs: 'flex-start', sm: 'center' }}
            spacing={1}
          >
            <Typography variant="body2" color="text.secondary">
              © {new Date().getFullYear()} RentFlow — Nền tảng Quản lý &amp; Cho thuê Nhà trọ Việt Nam.
            </Typography>
            <Typography variant="caption" color="text.secondary">
              Minh bạch hợp đồng • Chốt điện nước có ảnh • Thanh toán VietQR
            </Typography>
          </Stack>
        </Container>
      </Box>
    </Box>
  );
}
