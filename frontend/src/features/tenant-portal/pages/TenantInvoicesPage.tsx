import CameraAltRoundedIcon from '@mui/icons-material/CameraAltRounded';
import PictureAsPdfRoundedIcon from '@mui/icons-material/PictureAsPdfRounded';
import QrCode2RoundedIcon from '@mui/icons-material/QrCode2Rounded';
import ReceiptLongRoundedIcon from '@mui/icons-material/ReceiptLongRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Divider,
  Stack,
  Tab,
  Tabs,
  Typography,
} from '@mui/material';
import { useState } from 'react';
import { tenantPortalApi } from '@/features/tenant-portal/api/tenantPortal.api';
import {
  useTenantInvoicesQuery,
  useTenantMeterReadingsQuery,
} from '@/features/tenant-portal/hooks/useTenantPortal';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { INVOICE_STATUS_MAP } from '@/shared/constants/statusMaps';
import { formatDate, formatDateTime, formatVnd } from '@/shared/utils/format';

export function TenantInvoicesPage() {
  const [tab, setTab] = useState(0);
  const [expandedQrId, setExpandedQrId] = useState<string | null>(null);
  const [pdfError, setPdfError] = useState<string | null>(null);

  const { data: invoices = [], isLoading: invLoading, error: invError } = useTenantInvoicesQuery();
  const { data: readings = [], isLoading: metersLoading } = useTenantMeterReadingsQuery();

  const handleOpenPdf = async (invoiceId: string) => {
    setPdfError(null);
    try {
      const doc = await tenantPortalApi.getMyInvoicePdfUrl(invoiceId);
      window.open(doc.url, '_blank', 'noopener,noreferrer');
    } catch (err) {
      setPdfError(extractApiErrorMessage(err, 'Không thể tải phiếu thu PDF'));
    }
  };

  return (
    <Stack spacing={2.5}>
      <Box>
        <Typography variant="h6" fontWeight={700}>
          Hóa đơn &amp; Ảnh công tơ
        </Typography>
        <Typography variant="caption" color="text.secondary">
          Đối chiếu ảnh chụp đồng hồ điện nước, quét mã VietQR đóng tiền và tải phiếu thu PDF
        </Typography>
      </Box>

      <Tabs
        value={tab}
        onChange={(_e, next) => setTab(next)}
        variant="fullWidth"
        sx={{ bgcolor: 'white', borderRadius: 2.5, border: '1px solid', borderColor: 'divider' }}
      >
        <Tab
          icon={<ReceiptLongRoundedIcon fontSize="small" />}
          iconPosition="start"
          label={`Hóa đơn (${invoices.length})`}
        />
        <Tab
          icon={<CameraAltRoundedIcon fontSize="small" />}
          iconPosition="start"
          label={`Ảnh công tơ (${readings.length})`}
        />
      </Tabs>

      {pdfError && (
        <Alert severity="error" onClose={() => setPdfError(null)}>
          {pdfError}
        </Alert>
      )}
      {invError && (
        <Alert severity="error">
          {extractApiErrorMessage(invError, 'Không thể tải danh sách hóa đơn')}
        </Alert>
      )}

      {/* TAB 0: INVOICES + VIETQR */}
      {tab === 0 && (
        <>
          {invLoading ? (
            <Box className="py-12 flex justify-center">
              <CircularProgress />
            </Box>
          ) : invoices.length === 0 ? (
            <Card variant="outlined" sx={{ borderRadius: 3, p: 4, textAlign: 'center' }}>
              <ReceiptLongRoundedIcon sx={{ fontSize: 42, color: 'text.disabled', mb: 1 }} />
              <Typography variant="subtitle2" fontWeight={700}>
                Chưa có hóa đơn nào được phát hành
              </Typography>
            </Card>
          ) : (
            <Stack spacing={2}>
              {invoices.map((inv) => {
                const meta = INVOICE_STATUS_MAP[inv.status];
                const showQr = expandedQrId === inv.id;

                return (
                  <Card key={inv.id} variant="outlined" sx={{ borderRadius: 3 }}>
                    <CardContent>
                      <Stack direction="row" justifyContent="space-between" alignItems="flex-start" spacing={1}>
                        <Box>
                          <Typography variant="subtitle1" fontWeight={700}>
                            Kỳ {inv.billingMonth} — {inv.invoiceCode}
                          </Typography>
                          <Typography variant="caption" color="text.secondary">
                            Phòng {inv.roomNumber} • Hạn đóng: {formatDate(inv.dueDate)}
                          </Typography>
                        </Box>
                        <Chip
                          size="small"
                          label={meta?.label ?? inv.status}
                          color={meta?.color ?? 'default'}
                        />
                      </Stack>

                      <Divider sx={{ my: 1.25 }} />

                      <Stack spacing={0.5}>
                        {inv.items.map((item) => (
                          <Stack key={item.id} direction="row" justifyContent="space-between">
                            <Typography variant="caption" color="text.secondary">
                              {item.description} ({item.quantity} {item.unitLabel ?? ''})
                            </Typography>
                            <Typography variant="caption" fontWeight={600}>
                              {formatVnd(item.amount)}
                            </Typography>
                          </Stack>
                        ))}
                      </Stack>

                      <Divider sx={{ my: 1.25 }} />

                      <Stack direction="row" justifyContent="space-between" alignItems="center">
                        <Typography variant="body2" fontWeight={700}>
                          Tổng cộng: {formatVnd(inv.totalAmount)}
                        </Typography>
                        <Typography variant="body2" fontWeight={800} color="error.main">
                          Còn nợ: {formatVnd(inv.remainingAmount)}
                        </Typography>
                      </Stack>

                      <Stack direction="row" spacing={1} sx={{ mt: 1.75 }} flexWrap="wrap">
                        {inv.vietqrUrl && inv.remainingAmount > 0 && (
                          <Button
                            size="small"
                            variant="contained"
                            startIcon={<QrCode2RoundedIcon />}
                            onClick={() => setExpandedQrId(showQr ? null : inv.id)}
                          >
                            {showQr ? 'Ẩn mã VietQR' : 'Quét VietQR đóng tiền'}
                          </Button>
                        )}
                        {inv.hasPdf && (
                          <Button
                            size="small"
                            variant="outlined"
                            startIcon={<PictureAsPdfRoundedIcon />}
                            onClick={() => handleOpenPdf(inv.id)}
                          >
                            Phiếu thu PDF
                          </Button>
                        )}
                      </Stack>

                      {showQr && inv.vietqrUrl && (
                        <Box className="mt-3 p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-center">
                          <Box
                            component="img"
                            src={inv.vietqrUrl}
                            alt={`VietQR ${inv.invoiceCode}`}
                            sx={{ width: 220, maxWidth: '100%', mx: 'auto', borderRadius: 2, bgcolor: 'white', p: 1 }}
                          />
                          <Typography variant="caption" display="block" sx={{ mt: 1 }}>
                            {inv.bankCode} • <strong>{inv.bankAccountNumber}</strong> • {inv.bankAccountName}
                          </Typography>
                          <Typography variant="caption" color="text.secondary" display="block">
                            Số tiền: <strong>{formatVnd(inv.remainingAmount)}</strong>
                          </Typography>
                        </Box>
                      )}
                    </CardContent>
                  </Card>
                );
              })}
            </Stack>
          )}
        </>
      )}

      {/* TAB 1: METER READING PHOTOS */}
      {tab === 1 && (
        <>
          {metersLoading ? (
            <Box className="py-12 flex justify-center">
              <CircularProgress />
            </Box>
          ) : readings.length === 0 ? (
            <Card variant="outlined" sx={{ borderRadius: 3, p: 4, textAlign: 'center' }}>
              <CameraAltRoundedIcon sx={{ fontSize: 42, color: 'text.disabled', mb: 1 }} />
              <Typography variant="subtitle2" fontWeight={700}>
                Chưa có ảnh chốt chỉ số công tơ nào
              </Typography>
            </Card>
          ) : (
            <Stack spacing={2}>
              {readings.map((r) => (
                <Card key={r.id} variant="outlined" sx={{ borderRadius: 3, overflow: 'hidden' }}>
                  <Box
                    component="a"
                    href={r.photoUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    sx={{ display: 'block' }}
                  >
                    <Box
                      component="img"
                      src={r.photoUrl}
                      alt={`Công tơ ${r.serviceName} ${r.billingMonth}`}
                      sx={{ width: '100%', height: 190, objectFit: 'cover', display: 'block' }}
                    />
                  </Box>
                  <CardContent>
                    <Stack direction="row" justifyContent="space-between" alignItems="center">
                      <Typography variant="subtitle2" fontWeight={700}>
                        {r.serviceName} — Kỳ {r.billingMonth}
                      </Typography>
                      <Chip
                        size="small"
                        color="primary"
                        label={`${r.usageAmount} ${r.unitLabel}`}
                      />
                    </Stack>
                    <Typography variant="caption" color="text.secondary" display="block" sx={{ mt: 0.5 }}>
                      Chỉ số cũ: <strong>{r.previousIndex}</strong> → Chỉ số mới:{' '}
                      <strong>{r.currentIndex}</strong> • Chốt lúc {formatDateTime(r.recordedAt)}
                    </Typography>
                  </CardContent>
                </Card>
              ))}
            </Stack>
          )}
        </>
      )}
    </Stack>
  );
}
