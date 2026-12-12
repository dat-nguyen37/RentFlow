import DescriptionRoundedIcon from '@mui/icons-material/DescriptionRounded';
import NotificationsActiveRoundedIcon from '@mui/icons-material/NotificationsActiveRounded';
import ReceiptLongRoundedIcon from '@mui/icons-material/ReceiptLongRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Divider,
  Stack,
  Typography,
} from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { useCurrentUser } from '@/features/auth/hooks/useAuth';
import { useAuthStore } from '@/features/auth/store/authStore';
import { useTenantContractsQuery } from '@/features/contracts/hooks/useContracts';
import {
  useMarkNotificationReadMutation,
  useMyNotificationsQuery,
  useTenantInvoicesQuery,
} from '@/features/tenant-portal/hooks/useTenantPortal';
import { CONTRACT_STATUS_MAP } from '@/shared/constants/statusMaps';
import { formatDate, formatDateTime, formatVnd } from '@/shared/utils/format';

export function TenantHomePage() {
  const storeUser = useAuthStore((s) => s.user);
  const { data: profile } = useCurrentUser();
  const user = profile ?? storeUser;

  const { data: contracts = [] } = useTenantContractsQuery();
  const { data: invoices = [] } = useTenantInvoicesQuery();
  const { data: notifications = [] } = useMyNotificationsQuery();
  const markReadMutation = useMarkNotificationReadMutation();

  const activeContract =
    contracts.find((c) => c.status === 'ACTIVE') ??
    contracts.find((c) => c.status === 'PENDING_SIGNATURES') ??
    null;

  const unpaidInvoices = invoices.filter(
    (i) => i.status === 'ISSUED' || i.status === 'PARTIALLY_PAID' || i.status === 'OVERDUE',
  );
  const totalUnpaid = unpaidInvoices.reduce((sum, i) => sum + i.remainingAmount, 0);

  return (
    <Stack spacing={2.5}>
      <Card elevation={0} className="border border-emerald-200 bg-emerald-50/70 rounded-2xl">
        <CardContent>
          <Stack spacing={0.75}>
            <Chip label="Khách thuê" color="primary" size="small" sx={{ alignSelf: 'flex-start' }} />
            <Typography variant="h6" fontWeight={700}>
              Chào {user?.fullName ?? 'bạn'}
            </Typography>
            <Typography variant="body2" color="text.secondary">
              Xem hợp đồng điện tử, ảnh chụp công tơ, quét VietQR đóng tiền và gửi yêu cầu sửa chữa.
            </Typography>
          </Stack>
        </CardContent>
      </Card>

      {unpaidInvoices.length > 0 && (
        <Alert
          severity="warning"
          action={
            <Button component={RouterLink} to="/tenant/invoices" size="small" color="inherit">
              Thanh toán
            </Button>
          }
        >
          Bạn có <strong>{unpaidInvoices.length}</strong> hóa đơn chưa thanh toán — Tổng còn nợ:{' '}
          <strong>{formatVnd(totalUnpaid)}</strong>.
        </Alert>
      )}

      {activeContract ? (
        <Card variant="outlined" sx={{ borderRadius: 3 }}>
          <CardContent>
            <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 1 }}>
              <Stack direction="row" spacing={1} alignItems="center">
                <DescriptionRoundedIcon color="primary" fontSize="small" />
                <Typography variant="subtitle1" fontWeight={700}>
                  Phòng {activeContract.roomNumber} — {activeContract.buildingName}
                </Typography>
              </Stack>
              <Chip
                size="small"
                label={CONTRACT_STATUS_MAP[activeContract.status]?.label ?? activeContract.status}
                color={CONTRACT_STATUS_MAP[activeContract.status]?.color ?? 'default'}
              />
            </Stack>
            <Typography variant="body2" color="text.secondary">
              {activeContract.buildingAddress}
            </Typography>
            <Divider sx={{ my: 1.25 }} />
            <Typography variant="body2">
              Giá thuê: <strong>{formatVnd(activeContract.monthlyRent)}/tháng</strong> • Hạn HĐ:{' '}
              <strong>{formatDate(activeContract.endDate)}</strong>
            </Typography>
            <Stack direction="row" spacing={1} sx={{ mt: 1.5 }}>
              <Button
                component={RouterLink}
                to="/tenant/contracts"
                size="small"
                variant="outlined"
              >
                {activeContract.status === 'PENDING_SIGNATURES' ? 'Ký hợp đồng' : 'Xem hợp đồng'}
              </Button>
              <Button
                component={RouterLink}
                to="/tenant/invoices"
                size="small"
                variant="contained"
                startIcon={<ReceiptLongRoundedIcon />}
              >
                Hóa đơn &amp; VietQR
              </Button>
            </Stack>
          </CardContent>
        </Card>
      ) : (
        <Alert severity="info">
          Chưa có hợp đồng đang hiệu lực gắn với tài khoản <strong>{user?.email}</strong>.
        </Alert>
      )}

      {/* In-App Notifications */}
      <Card variant="outlined" sx={{ borderRadius: 3 }}>
        <CardContent>
          <Stack direction="row" spacing={1} alignItems="center" sx={{ mb: 1.5 }}>
            <NotificationsActiveRoundedIcon color="primary" fontSize="small" />
            <Typography variant="subtitle1" fontWeight={700}>
              Thông báo mới nhất ({notifications.filter((n) => !n.isRead).length} chưa đọc)
            </Typography>
          </Stack>
          {notifications.length === 0 ? (
            <Typography variant="body2" color="text.secondary">
              Chưa có thông báo nào.
            </Typography>
          ) : (
            <Stack spacing={1.25}>
              {notifications.slice(0, 8).map((n) => (
                <Box
                  key={n.id}
                  onClick={() => {
                    if (!n.isRead) markReadMutation.mutate(n.id);
                  }}
                  className={`p-3 rounded-xl border cursor-pointer ${
                    n.isRead ? 'bg-white border-slate-200' : 'bg-emerald-50/70 border-emerald-200'
                  }`}
                >
                  <Stack direction="row" justifyContent="space-between" alignItems="center">
                    <Typography variant="body2" fontWeight={n.isRead ? 600 : 700}>
                      {n.title}
                    </Typography>
                    {!n.isRead && <Chip size="small" label="Mới" color="primary" sx={{ height: 18, fontSize: 10 }} />}
                  </Stack>
                  <Typography variant="caption" color="text.secondary" display="block" sx={{ mt: 0.25 }}>
                    {n.content}
                  </Typography>
                  <Typography variant="caption" color="text.disabled">
                    {formatDateTime(n.createdAt)}
                  </Typography>
                </Box>
              ))}
            </Stack>
          )}
        </CardContent>
      </Card>
    </Stack>
  );
}
