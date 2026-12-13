import AddRoundedIcon from '@mui/icons-material/AddRounded';
import CalculateRoundedIcon from '@mui/icons-material/CalculateRounded';
import ReceiptLongRoundedIcon from '@mui/icons-material/ReceiptLongRounded';
import SendRoundedIcon from '@mui/icons-material/SendRounded';
import SpeedRoundedIcon from '@mui/icons-material/SpeedRounded';
import VisibilityRoundedIcon from '@mui/icons-material/VisibilityRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Grid2 as Grid,
  MenuItem,
  Stack,
  Tab,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Tabs,
  TextField,
  Typography,
} from '@mui/material';
import { useEffect, useState } from 'react';
import { InvoiceDetailDrawer } from '@/features/billing/components/InvoiceDetailDrawer';
import { RecordMeterReadingDialog } from '@/features/billing/components/RecordMeterReadingDialog';
import {
  useGenerateBatchInvoicesMutation,
  useIssueBatchInvoicesMutation,
  useManageInvoicesQuery,
  useMeterReadingsQuery,
} from '@/features/billing/hooks/useBilling';
import type { InvoiceStatus } from '@/features/billing/types/billing.types';
import { useBuildingsQuery } from '@/features/buildings/hooks/useBuildings';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { AppTablePagination } from '@/shared/components/AppTablePagination';
import { INVOICE_STATUS_MAP } from '@/shared/constants/statusMaps';
import { useTablePagination } from '@/shared/hooks/useTablePagination';
import { formatDate, formatDateTime, formatVnd } from '@/shared/utils/format';

function currentBillingMonth(): string {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
}

export function BillingPage() {
  const [activeTab, setActiveTab] = useState(0);
  const [buildingId, setBuildingId] = useState('');
  const [billingMonth, setBillingMonth] = useState(currentBillingMonth);
  const [statusFilter, setStatusFilter] = useState<InvoiceStatus | ''>('');

  const [meterDialogOpen, setMeterDialogOpen] = useState(false);
  const [selectedInvoiceId, setSelectedInvoiceId] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const { data: buildings = [] } = useBuildingsQuery();

  useEffect(() => {
    if (!buildingId && buildings.length > 0) {
      setBuildingId(buildings[0].id);
    }
  }, [buildingId, buildings]);

  const { data: meterReadings = [], isLoading: metersLoading } = useMeterReadingsQuery(
    buildingId || null,
    billingMonth,
  );
  const { data: invoices = [], isLoading: invoicesLoading } = useManageInvoicesQuery({
    buildingId: buildingId || undefined,
    billingMonth: billingMonth || undefined,
    status: statusFilter || undefined,
  });

  const generateBatchMutation = useGenerateBatchInvoicesMutation();
  const issueBatchMutation = useIssueBatchInvoicesMutation();

  const handleGenerateBatch = async () => {
    if (!buildingId) return;
    setFeedback(null);
    try {
      const created = await generateBatchMutation.mutateAsync({ buildingId, billingMonth });
      setFeedback({
        type: 'success',
        text:
          created.length > 0
            ? `Đã tính thành công ${created.length} hóa đơn nháp cho kỳ ${billingMonth}`
            : `Không có hợp đồng mới nào cần lập hóa đơn cho kỳ ${billingMonth}`,
      });
      setActiveTab(1);
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể tính hóa đơn hàng loạt') });
    }
  };

  const handleIssueBatch = async () => {
    if (!buildingId) return;
    setFeedback(null);
    try {
      const issued = await issueBatchMutation.mutateAsync({ buildingId, billingMonth });
      setFeedback({
        type: 'success',
        text: `Đã phát hành ${issued.length} hóa đơn kỳ ${billingMonth} và gửi VietQR PDF + Email cho khách thuê.`,
      });
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể phát hành hàng loạt') });
    }
  };

  const totalAmountAll = invoices.reduce((sum, i) => sum + i.totalAmount, 0);
  const totalPaidAll = invoices.reduce((sum, i) => sum + i.paidAmount, 0);
  const totalRemainingAll = invoices.reduce((sum, i) => sum + i.remainingAmount, 0);
  const draftCount = invoices.filter((i) => i.status === 'DRAFT').length;
  const meterPagination = useTablePagination(meterReadings, 10);
  const invoicePagination = useTablePagination(invoices, 10);

  return (
    <Stack spacing={3}>
      <Stack
        direction={{ xs: 'column', md: 'row' }}
        justifyContent="space-between"
        alignItems={{ xs: 'flex-start', md: 'center' }}
        spacing={2}
      >
        <Box>
          <Typography variant="h5" fontWeight={700}>
            Chốt điện nước &amp; Hóa đơn VietQR
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Chốt chỉ số có ảnh công tơ, tính hóa đơn hàng loạt bằng Strategy Pattern và phát hành phiếu thu VietQR PDF.
          </Typography>
        </Box>

        <Stack direction="row" spacing={1.25} flexWrap="wrap">
          <Button
            variant="outlined"
            startIcon={<AddRoundedIcon />}
            disabled={!buildingId}
            onClick={() => setMeterDialogOpen(true)}
          >
            Chốt chỉ số công tơ
          </Button>
          <Button
            variant="contained"
            startIcon={<CalculateRoundedIcon />}
            disabled={!buildingId || generateBatchMutation.isPending}
            onClick={handleGenerateBatch}
          >
            {generateBatchMutation.isPending ? 'Đang tính...' : 'Tính hóa đơn hàng loạt'}
          </Button>
        </Stack>
      </Stack>

      {/* Filter Bar */}
      <Card variant="outlined" sx={{ borderRadius: 3, p: 2 }}>
        <Grid container spacing={2} alignItems="center">
          <Grid size={{ xs: 12, sm: 4 }}>
            <TextField
              select
              size="small"
              label="Khu trọ"
              value={buildingId}
              onChange={(e) => setBuildingId(e.target.value)}
              fullWidth
            >
              {buildings.map((b) => (
                <MenuItem key={b.id} value={b.id}>
                  {b.name} ({b.code})
                </MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid size={{ xs: 12, sm: 4 }}>
            <TextField
              label="Kỳ thanh toán (YYYY-MM)"
              type="month"
              size="small"
              slotProps={{ inputLabel: { shrink: true } }}
              value={billingMonth}
              onChange={(e) => setBillingMonth(e.target.value)}
              fullWidth
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 4 }}>
            <TextField
              select
              size="small"
              label="Trạng thái hóa đơn"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value as InvoiceStatus | '')}
              fullWidth
            >
              <MenuItem value="">Tất cả trạng thái</MenuItem>
              {Object.entries(INVOICE_STATUS_MAP).map(([key, meta]) => (
                <MenuItem key={key} value={key}>
                  {meta.label}
                </MenuItem>
              ))}
            </TextField>
          </Grid>
        </Grid>
      </Card>

      {feedback && (
        <Alert severity={feedback.type} onClose={() => setFeedback(null)}>
          {feedback.text}
        </Alert>
      )}

      {/* KPIs */}
      <Grid container spacing={2}>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Tổng giá trị hóa đơn kỳ {billingMonth}
              </Typography>
              <Typography variant="h5" fontWeight={800} color="primary.main">
                {formatVnd(totalAmountAll)}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Đã thu
              </Typography>
              <Typography variant="h5" fontWeight={800} color="success.main">
                {formatVnd(totalPaidAll)}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Còn phải thu (Công nợ)
              </Typography>
              <Typography variant="h5" fontWeight={800} color="error.main">
                {formatVnd(totalRemainingAll)}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
      </Grid>

      <Card variant="outlined" sx={{ borderRadius: 3, overflow: 'hidden' }}>
        <Tabs
          value={activeTab}
          onChange={(_e, next) => setActiveTab(next)}
          sx={{ borderBottom: 1, borderColor: 'divider', bgcolor: 'grey.50', px: 2 }}
        >
          <Tab
            icon={<SpeedRoundedIcon fontSize="small" />}
            iconPosition="start"
            label={`Chỉ số điện nước (${meterReadings.length})`}
          />
          <Tab
            icon={<ReceiptLongRoundedIcon fontSize="small" />}
            iconPosition="start"
            label={`Hóa đơn kỳ ${billingMonth} (${invoices.length})`}
          />
        </Tabs>

        {/* TAB 0: METER READINGS */}
        {activeTab === 0 && (
          <Box sx={{ p: 2 }}>
            {metersLoading ? (
              <Box className="py-10 flex justify-center">
                <CircularProgress size={26} />
              </Box>
            ) : meterReadings.length === 0 ? (
              <Box className="py-10 text-center">
                <Typography variant="body2" color="text.secondary" gutterBottom>
                  Chưa có chỉ số điện nước nào được chốt trong kỳ {billingMonth}.
                </Typography>
                <Button
                  size="small"
                  variant="outlined"
                  startIcon={<AddRoundedIcon />}
                  disabled={!buildingId}
                  onClick={() => setMeterDialogOpen(true)}
                >
                  Chốt chỉ số đầu tiên
                </Button>
              </Box>
            ) : (
              <TableContainer>
                <Table size="small">
                  <TableHead>
                    <TableRow>
                      <TableCell>Phòng</TableCell>
                      <TableCell>Dịch vụ</TableCell>
                      <TableCell align="right">Số cũ</TableCell>
                      <TableCell align="right">Số mới</TableCell>
                      <TableCell align="right">Tiêu thụ</TableCell>
                      <TableCell>Ảnh công tơ</TableCell>
                      <TableCell>Thời gian chốt</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {meterPagination.paginatedItems.map((r) => (
                      <TableRow key={r.id} hover>
                        <TableCell>
                          <Typography variant="body2" fontWeight={700}>
                            Phòng {r.roomNumber}
                          </Typography>
                        </TableCell>
                        <TableCell>{r.serviceName}</TableCell>
                        <TableCell align="right">{r.previousIndex}</TableCell>
                        <TableCell align="right">{r.currentIndex}</TableCell>
                        <TableCell align="right">
                          <Typography variant="body2" fontWeight={700} color="primary.main">
                            {r.usageAmount} {r.unitLabel}
                          </Typography>
                        </TableCell>
                        <TableCell>
                          <Box
                            component="a"
                            href={r.photoUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                          >
                            <Box
                              component="img"
                              src={r.photoUrl}
                              alt="Công tơ"
                              sx={{ width: 52, height: 38, objectFit: 'cover', borderRadius: 1 }}
                            />
                          </Box>
                        </TableCell>
                        <TableCell>
                          <Typography variant="caption" color="text.secondary">
                            {formatDateTime(r.recordedAt)} • {r.recordedByName}
                          </Typography>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
                <AppTablePagination
                  count={meterPagination.totalCount}
                  page={meterPagination.page}
                  rowsPerPage={meterPagination.rowsPerPage}
                  onPageChange={meterPagination.setPage}
                  onRowsPerPageChange={meterPagination.setRowsPerPage}
                />
              </TableContainer>
            )}
          </Box>
        )}

        {/* TAB 1: INVOICES */}
        {activeTab === 1 && (
          <Box sx={{ p: 2 }}>
            {draftCount > 0 && (
              <Box className="mb-3 flex justify-end">
                <Button
                  size="small"
                  variant="contained"
                  color="success"
                  startIcon={<SendRoundedIcon />}
                  disabled={issueBatchMutation.isPending}
                  onClick={handleIssueBatch}
                >
                  {issueBatchMutation.isPending
                    ? 'Đang phát hành...'
                    : `Phát hành tất cả ${draftCount} hóa đơn Nháp`}
                </Button>
              </Box>
            )}

            {invoicesLoading ? (
              <Box className="py-10 flex justify-center">
                <CircularProgress size={26} />
              </Box>
            ) : invoices.length === 0 ? (
              <Box className="py-10 text-center">
                <Typography variant="body2" color="text.secondary" gutterBottom>
                  Chưa có hóa đơn nào cho kỳ {billingMonth}. Hãy chốt chỉ số điện nước rồi nhấn &quot;Tính hóa đơn hàng loạt&quot;.
                </Typography>
              </Box>
            ) : (
              <TableContainer>
                <Table size="small">
                  <TableHead>
                    <TableRow>
                      <TableCell>Mã HĐ &amp; Phòng</TableCell>
                      <TableCell>Khách thuê</TableCell>
                      <TableCell align="right">Tổng tiền</TableCell>
                      <TableCell align="right">Đã thu / Còn nợ</TableCell>
                      <TableCell>Hạn đóng</TableCell>
                      <TableCell>Trạng thái</TableCell>
                      <TableCell align="right">Thao tác</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {invoicePagination.paginatedItems.map((inv) => {
                      const meta = INVOICE_STATUS_MAP[inv.status];
                      return (
                        <TableRow key={inv.id} hover>
                          <TableCell>
                            <Typography variant="body2" fontWeight={700}>
                              {inv.invoiceCode}
                            </Typography>
                            <Typography variant="caption" color="text.secondary">
                              Phòng {inv.roomNumber} • {inv.buildingName}
                            </Typography>
                          </TableCell>
                          <TableCell>
                            <Typography variant="body2" fontWeight={600}>
                              {inv.tenantFullName}
                            </Typography>
                            <Typography variant="caption" color="text.secondary">
                              {inv.tenantPhone}
                            </Typography>
                          </TableCell>
                          <TableCell align="right">
                            <Typography variant="body2" fontWeight={700}>
                              {formatVnd(inv.totalAmount)}
                            </Typography>
                          </TableCell>
                          <TableCell align="right">
                            <Typography variant="caption" color="success.main" display="block">
                              Thu: {formatVnd(inv.paidAmount)}
                            </Typography>
                            <Typography variant="caption" color="error.main" display="block">
                              Nợ: {formatVnd(inv.remainingAmount)}
                            </Typography>
                          </TableCell>
                          <TableCell>{formatDate(inv.dueDate)}</TableCell>
                          <TableCell>
                            <Chip
                              size="small"
                              label={meta?.label ?? inv.status}
                              color={meta?.color ?? 'default'}
                            />
                          </TableCell>
                          <TableCell align="right">
                            <Button
                              size="small"
                              variant="outlined"
                              startIcon={<VisibilityRoundedIcon />}
                              onClick={() => setSelectedInvoiceId(inv.id)}
                            >
                              Chi tiết / Thu tiền
                            </Button>
                          </TableCell>
                        </TableRow>
                      );
                    })}
                  </TableBody>
                </Table>
                <AppTablePagination
                  count={invoicePagination.totalCount}
                  page={invoicePagination.page}
                  rowsPerPage={invoicePagination.rowsPerPage}
                  onPageChange={invoicePagination.setPage}
                  onRowsPerPageChange={invoicePagination.setRowsPerPage}
                />
              </TableContainer>
            )}
          </Box>
        )}
      </Card>

      {buildingId && (
        <RecordMeterReadingDialog
          open={meterDialogOpen}
          buildingId={buildingId}
          billingMonth={billingMonth}
          onClose={() => setMeterDialogOpen(false)}
        />
      )}

      <InvoiceDetailDrawer
        invoiceId={selectedInvoiceId}
        onClose={() => setSelectedInvoiceId(null)}
      />
    </Stack>
  );
}
