import { Alert, Box, Card, CardContent, Chip, Grid2, Stack, Typography } from '@mui/material';
import { useCurrentUser } from '@/features/auth/hooks/useAuth';
import { useAuthStore } from '@/features/auth/store/authStore';
import { USER_ROLE_LABELS } from '@/shared/constants/statusMaps';
import { formatVnd } from '@/shared/utils/format';

export function LandlordDashboardPage() {
  const storeUser = useAuthStore((s) => s.user);
  const { data: profile } = useCurrentUser();
  const user = profile ?? storeUser;

  const kpis = [
    { label: 'Tổng khu trọ', value: '0', hint: 'Sẵn sàng thiết lập ở Phase 2' },
    { label: 'Phòng đang cho thuê', value: '0 / 0', hint: 'Tỷ lệ lấp đầy 0%' },
    { label: 'Doanh thu tháng này', value: formatVnd(0), hint: 'Đồng bộ từ hóa đơn VietQR' },
    { label: 'Công nợ chưa thu', value: formatVnd(0), hint: 'Cập nhật theo thời gian thực' },
  ];

  return (
    <Stack spacing={3}>
      <Box className="flex flex-wrap items-center justify-between gap-2">
        <Box>
          <Typography variant="h5" fontWeight={700}>
            Xin chào, {user?.fullName ?? 'Chủ trọ'}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Bảng điều khiển vận hành đa khu trọ — Phân quyền:{' '}
            <strong>{user ? USER_ROLE_LABELS[user.role] : '—'}</strong>
          </Typography>
        </Box>
        <Chip label="Phase 1 • Hạ tầng & Xác thực sẵn sàng" color="success" variant="outlined" />
      </Box>

      <Grid2 container spacing={2.5}>
        {kpis.map((kpi) => (
          <Grid2 key={kpi.label} size={{ xs: 12, sm: 6, lg: 3 }}>
            <Card elevation={0} className="border border-slate-200 rounded-2xl">
              <CardContent>
                <Typography variant="caption" color="text.secondary" fontWeight={600}>
                  {kpi.label}
                </Typography>
                <Typography variant="h5" fontWeight={700} className="mt-1">
                  {kpi.value}
                </Typography>
                <Typography variant="caption" color="text.secondary">
                  {kpi.hint}
                </Typography>
              </CardContent>
            </Card>
          </Grid2>
        ))}
      </Grid2>

      <Alert severity="info">
        Hệ thống đã xác thực thành công bằng JWT Access/Refresh Token. Các phân hệ Khu trọ, Phòng, Hợp đồng và
        Hóa đơn sẽ được mở dần từ Phase 2 đến Phase 6.
      </Alert>
    </Stack>
  );
}
