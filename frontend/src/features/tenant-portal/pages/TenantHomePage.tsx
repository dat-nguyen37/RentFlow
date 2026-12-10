import { Alert, Card, CardContent, Chip, Stack, Typography } from '@mui/material';
import { useCurrentUser } from '@/features/auth/hooks/useAuth';
import { useAuthStore } from '@/features/auth/store/authStore';

export function TenantHomePage() {
  const storeUser = useAuthStore((s) => s.user);
  const { data: profile } = useCurrentUser();
  const user = profile ?? storeUser;

  return (
    <Stack spacing={2.5}>
      <Card elevation={0} className="border border-emerald-200 bg-emerald-50/70 rounded-2xl">
        <CardContent>
          <Stack spacing={1}>
            <Chip label="Khách thuê" color="primary" size="small" sx={{ alignSelf: 'flex-start' }} />
            <Typography variant="h6" fontWeight={700}>
              Chào {user?.fullName ?? 'bạn'}
            </Typography>
            <Typography variant="body2" color="text.secondary">
              Theo dõi hợp đồng thuê phòng, ảnh chụp công tơ điện nước, quét mã VietQR đóng tiền và gửi yêu cầu sửa
              chữa ngay trên điện thoại.
            </Typography>
          </Stack>
        </CardContent>
      </Card>

      <Alert severity="info">
        Chưa có hợp đồng đang hiệu lực gắn với tài khoản <strong>{user?.email}</strong>. Khi Chủ trọ tạo hợp đồng
        điện tử ở Phase 4, thông tin phòng và hóa đơn sẽ hiển thị tại đây.
      </Alert>
    </Stack>
  );
}
