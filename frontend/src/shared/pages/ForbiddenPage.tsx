import LockOutlinedIcon from '@mui/icons-material/LockOutlined';
import { Box, Button, Container, Stack, Typography } from '@mui/material';
import { Link as RouterLink, useLocation } from 'react-router-dom';

export function ForbiddenPage() {
  const location = useLocation();
  const fallbackPath = (location.state as { fallbackPath?: string } | null)?.fallbackPath ?? '/';

  return (
    <Container maxWidth="sm" className="py-20 text-center">
      <Stack spacing={2.5} alignItems="center">
        <Box className="w-14 h-14 rounded-2xl bg-red-50 text-red-600 flex items-center justify-center">
          <LockOutlinedIcon fontSize="large" />
        </Box>
        <Typography variant="h4" fontWeight={700}>
          403 — Không có quyền truy cập
        </Typography>
        <Typography variant="body2" color="text.secondary">
          Tài khoản hiện tại của bạn không có quyền mở trang này.
        </Typography>
        <Button component={RouterLink} to={fallbackPath} variant="contained">
          Quay về trang chính
        </Button>
      </Stack>
    </Container>
  );
}
