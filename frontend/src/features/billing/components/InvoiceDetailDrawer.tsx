import AddRoundedIcon from '@mui/icons-material/AddRounded';
import CloseRoundedIcon from '@mui/icons-material/CloseRounded';
import PaymentsRoundedIcon from '@mui/icons-material/PaymentsRounded';
import PictureAsPdfRoundedIcon from '@mui/icons-material/PictureAsPdfRounded';
import QrCode2RoundedIcon from '@mui/icons-material/QrCode2Rounded';
import SendRoundedIcon from '@mui/icons-material/SendRounded';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Divider,
  Drawer,
  Grid2 as Grid,
  IconButton,
  MenuItem,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';
import { useEffect, useState, type FormEvent } from 'react';
import { billingApi } from '@/features/billing/api/billing.api';
import {
  useAddInvoiceAdjustmentMutation,
  useInvoiceDetailQuery,
  useInvoicePaymentsQuery,
  useIssueInvoiceMutation,
  useRecordPaymentMutation,
  useSimulateSepayMutation,
} from '@/features/billing/hooks/useBilling';
import type { PaymentMethod } from '@/features/billing/types/billing.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { INVOICE_STATUS_MAP, PAYMENT_METHOD_LABELS } from '@/shared/constants/statusMaps';
import { formatDate, formatDateTime, formatVnd } from '@/shared/utils/format';

interface InvoiceDetailDrawerProps {
  invoiceId: string | null;
  onClose: () => void;
}

export function InvoiceDetailDrawer({ invoiceId, onClose }: InvoiceDetailDrawerProps) {
  const { data: invoice, isLoading } = useInvoiceDetailQuery(invoiceId);
  const { data: payments = [] } = useInvoicePaymentsQuery(invoiceId);

  const addAdjustmentMutation = useAddInvoiceAdjustmentMutation(invoiceId ?? '');
  const issueMutation = useIssueInvoiceMutation();
  const paymentMutation = useRecordPaymentMutation(invoiceId ?? '');
  const simulateSepayMutation = useSimulateSepayMutation(invoiceId ?? '');

  const [adjDesc, setAdjDesc] = useState('');
  const [adjAmount, setAdjAmount] = useState<number>(0);

  const [payAmount, setPayAmount] = useState<number>(0);
  const [payMethod, setPayMethod] = useState<PaymentMethod>('VIETQR');
  const [payRef, setPayRef] = useState('');
  const [payNotes, setPayNotes] = useState('');
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  useEffect(() => {
    setFeedback(null);
    if (invoice) {
      setPayAmount(Math.round(invoice.remainingAmount));
    }
  }, [invoice, invoiceId]);

  const handleAddAdjustment = async (event: FormEvent) => {
    event.preventDefault();
    if (!invoice) return;
    setFeedback(null);
    try {
      await addAdjustmentMutation.mutateAsync({
        description: adjDesc.trim(),
        amount: Number(adjAmount) || 0,
      });
      setAdjDesc('');
      setAdjAmount(0);
      setFeedback({ type: 'success', text: 'Đã thêm khoản điều chỉnh phát sinh vào hóa đơn' });
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể thêm khoản điều chỉnh') });
    }
  };

  const handleIssue = async () => {
    if (!invoice) return;
    setFeedback(null);
    try {
      await issueMutation.mutateAsync(invoice.id);
      setFeedback({
        type: 'success',
        text: 'Đã phát hành hóa đơn! Hệ thống đang tạo PDF VietQR và gửi Email + Thông báo cho khách thuê.',
      });
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể phát hành hóa đơn') });
    }
  };

  const handleRecordPayment = async (event: FormEvent) => {
    event.preventDefault();
    if (!invoice) return;
    setFeedback(null);
    try {
      await paymentMutation.mutateAsync({
        amount: Number(payAmount) || 0,
        paymentMethod: payMethod,
        transactionRef: payRef.trim() || undefined,
        notes: payNotes.trim() || undefined,
      });
      setPayRef('');
      setPayNotes('');
      setFeedback({ type: 'success', text: 'Đã ghi nhận giao dịch thanh toán thành công!' });
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể ghi nhận thanh toán') });
    }
  };

  const handleOpenPdf = async () => {
    if (!invoice) return;
    try {
      const doc = await billingApi.getInvoicePdfUrl(invoice.id);
      window.open(doc.url, '_blank', 'noopener,noreferrer');
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Phiếu thu PDF đang được tạo, thử lại sau vài giây') });
    }
  };

  const statusMeta = invoice ? INVOICE_STATUS_MAP[invoice.status] : null;
  const canPay =
    invoice &&
    (invoice.status === 'ISSUED' ||
      invoice.status === 'PARTIALLY_PAID' ||
      invoice.status === 'OVERDUE');

  return (
    <Drawer
      anchor="right"
      open={Boolean(invoiceId)}
      onClose={onClose}
      PaperProps={{ sx: { width: { xs: '100%', sm: 640, md: 740 } } }}
    >
      <Box className="h-full flex flex-col">
        <Box className="px-5 py-4 flex items-center justify-between border-b border-slate-200 bg-white">
          <Box>
            <Stack direction="row" spacing={1} alignItems="center">
              <Typography variant="h6" fontWeight={700}>
                {invoice ? invoice.invoiceCode : 'Chi tiết hóa đơn'}
              </Typography>
              {statusMeta && <Chip size="small" label={statusMeta.label} color={statusMeta.color} />}
            </Stack>
            {invoice && (
              <Typography variant="caption" color="text.secondary">
                {invoice.buildingName} • Phòng {invoice.roomNumber} • Kỳ {invoice.billingMonth} • Hạn:{' '}
                {formatDate(invoice.dueDate)}
              </Typography>
            )}
          </Box>
          <IconButton onClick={onClose}>
            <CloseRoundedIcon />
          </IconButton>
        </Box>

        <Box className="flex-1 overflow-y-auto p-5">
          {feedback && (
            <Alert severity={feedback.type} onClose={() => setFeedback(null)} sx={{ mb: 2 }}>
              {feedback.text}
            </Alert>
          )}

          {isLoading || !invoice ? (
            <Box className="py-12 flex justify-center">
              <CircularProgress />
            </Box>
          ) : (
            <Stack spacing={3}>
              {/* Summary cards */}
              <Grid container spacing={1.5}>
                <Grid size={{ xs: 4 }}>
                  <Box className="p-3 rounded-xl bg-slate-50 border border-slate-200">
                    <Typography variant="caption" color="text.secondary">
                      Tổng hóa đơn
                    </Typography>
                    <Typography variant="subtitle1" fontWeight={800} color="primary.main">
                      {formatVnd(invoice.totalAmount)}
                    </Typography>
                  </Box>
                </Grid>
                <Grid size={{ xs: 4 }}>
                  <Box className="p-3 rounded-xl bg-slate-50 border border-slate-200">
                    <Typography variant="caption" color="text.secondary">
                      Đã thanh toán
                    </Typography>
                    <Typography variant="subtitle1" fontWeight={800} color="success.main">
                      {formatVnd(invoice.paidAmount)}
                    </Typography>
                  </Box>
                </Grid>
                <Grid size={{ xs: 4 }}>
                  <Box className="p-3 rounded-xl bg-slate-50 border border-slate-200">
                    <Typography variant="caption" color="text.secondary">
                      Còn phải thu
                    </Typography>
                    <Typography variant="subtitle1" fontWeight={800} color="error.main">
                      {formatVnd(invoice.remainingAmount)}
                    </Typography>
                  </Box>
                </Grid>
              </Grid>

              {/* Action buttons */}
              <Stack direction="row" spacing={1.5} flexWrap="wrap">
                {invoice.status === 'DRAFT' && (
                  <Button
                    variant="contained"
                    startIcon={<SendRoundedIcon />}
                    disabled={issueMutation.isPending}
                    onClick={handleIssue}
                  >
                    {issueMutation.isPending ? 'Đang phát hành...' : 'Phát hành hóa đơn & Gửi VietQR'}
                  </Button>
                )}
                {invoice.status !== 'DRAFT' && (
                  <Button
                    variant="outlined"
                    startIcon={<PictureAsPdfRoundedIcon />}
                    onClick={handleOpenPdf}
                  >
                    Tải Phiếu thu PDF (VietQR)
                  </Button>
                )}
              </Stack>

              {/* Itemized table */}
              <Box>
                <Typography variant="subtitle2" fontWeight={700} gutterBottom>
                  Chi tiết các khoản phí (lưu snapshot đơn giá)
                </Typography>
                <TableContainer className="border border-slate-200 rounded-xl">
                  <Table size="small">
                    <TableHead sx={{ bgcolor: 'grey.50' }}>
                      <TableRow>
                        <TableCell>Hạng mục</TableCell>
                        <TableCell align="center">SL</TableCell>
                        <TableCell align="right">Đơn giá</TableCell>
                        <TableCell align="right">Thành tiền</TableCell>
                      </TableRow>
                    </TableHead>
                    <TableBody>
                      {invoice.items.map((item) => (
                        <TableRow key={item.id}>
                          <TableCell>
                            <Typography variant="body2" fontWeight={600}>
                              {item.description}
                            </Typography>
                          </TableCell>
                          <TableCell align="center">
                            {item.quantity} {item.unitLabel ?? ''}
                          </TableCell>
                          <TableCell align="right">{formatVnd(item.unitPriceSnapshot)}</TableCell>
                          <TableCell align="right">
                            <Typography variant="body2" fontWeight={700}>
                              {formatVnd(item.amount)}
                            </Typography>
                          </TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </TableContainer>
              </Box>

              {/* Add adjustment on DRAFT */}
              {invoice.status === 'DRAFT' && (
                <Box
                  component="form"
                  onSubmit={handleAddAdjustment}
                  className="p-3.5 rounded-xl bg-slate-50 border border-slate-200"
                >
                  <Typography variant="subtitle2" fontWeight={700} sx={{ mb: 1.25 }}>
                    Cộng / Trừ khoản phát sinh đột xuất (số âm để giảm trừ)
                  </Typography>
                  <Grid container spacing={1.5} alignItems="center">
                    <Grid size={{ xs: 12, sm: 6 }}>
                      <TextField
                        label="Mô tả khoản phát sinh"
                        placeholder="VD: Hỗ trợ tiền mạng / Phí sửa khóa"
                        size="small"
                        value={adjDesc}
                        onChange={(e) => setAdjDesc(e.target.value)}
                        required
                        fullWidth
                      />
                    </Grid>
                    <Grid size={{ xs: 8, sm: 4 }}>
                      <TextField
                        label="Số tiền (VNĐ)"
                        type="number"
                        size="small"
                        value={adjAmount}
                        onChange={(e) => setAdjAmount(Number(e.target.value))}
                        required
                        fullWidth
                      />
                    </Grid>
                    <Grid size={{ xs: 4, sm: 2 }}>
                      <Button
                        type="submit"
                        variant="outlined"
                        size="small"
                        fullWidth
                        startIcon={<AddRoundedIcon />}
                        disabled={addAdjustmentMutation.isPending}
                      >
                        Thêm
                      </Button>
                    </Grid>
                  </Grid>
                </Box>
              )}

              {/* VietQR Preview */}
              {invoice.vietqrUrl && (
                <Box className="p-4 rounded-xl bg-emerald-50 border border-emerald-200">
                  <Stack direction="row" spacing={1} alignItems="center" sx={{ mb: 1.5 }}>
                    <QrCode2RoundedIcon color="primary" />
                    <Typography variant="subtitle2" fontWeight={700}>
                      Mã VietQR động thanh toán hóa đơn
                    </Typography>
                  </Stack>
                  <Grid container spacing={2} alignItems="center">
                    <Grid size={{ xs: 12, sm: 5 }} textAlign="center">
                      <Box
                        component="img"
                        src={invoice.vietqrUrl}
                        alt={`VietQR ${invoice.invoiceCode}`}
                        sx={{ width: 180, maxWidth: '100%', borderRadius: 2, bgcolor: 'white', p: 1 }}
                      />
                    </Grid>
                    <Grid size={{ xs: 12, sm: 7 }}>
                      <Typography variant="body2">
                        Ngân hàng: <strong>{invoice.bankCode}</strong>
                      </Typography>
                      <Typography variant="body2">
                        Số tài khoản: <strong>{invoice.bankAccountNumber}</strong>
                      </Typography>
                      <Typography variant="body2">
                        Chủ TK: <strong>{invoice.bankAccountName}</strong>
                      </Typography>
                      <Typography variant="body2">
                        Số tiền: <strong>{formatVnd(invoice.remainingAmount)}</strong>
                      </Typography>
                      {canPay && invoice.remainingAmount > 0 && (
                        <Button
                          size="small"
                          variant="outlined"
                          color="primary"
                          sx={{ mt: 1.5 }}
                          disabled={simulateSepayMutation.isPending}
                          onClick={async () => {
                            setFeedback(null);
                            try {
                              const res = await simulateSepayMutation.mutateAsync(undefined);
                              setFeedback({ type: 'success', text: res.message });
                            } catch (err) {
                              setFeedback({
                                type: 'error',
                                text: extractApiErrorMessage(err, 'Giả lập SePay thất bại'),
                              });
                            }
                          }}
                        >
                          {simulateSepayMutation.isPending
                            ? 'Đang gọi SePay Webhook...'
                            : 'Giả lập tiền về tự động (SePay)'}
                        </Button>
                      )}
                    </Grid>
                  </Grid>
                </Box>
              )}

              {/* Record payment */}
              {canPay && (
                <Box
                  component="form"
                  onSubmit={handleRecordPayment}
                  className="p-4 rounded-xl bg-slate-50 border border-slate-200"
                >
                  <Stack direction="row" spacing={1} alignItems="center" sx={{ mb: 1.5 }}>
                    <PaymentsRoundedIcon color="success" fontSize="small" />
                    <Typography variant="subtitle2" fontWeight={700}>
                      Ghi nhận thanh toán (toàn phần / từng phần)
                    </Typography>
                  </Stack>
                  <Grid container spacing={1.5}>
                    <Grid size={{ xs: 12, sm: 6 }}>
                      <TextField
                        label="Số tiền thu (VNĐ)"
                        type="number"
                        size="small"
                        slotProps={{ htmlInput: { min: 1000, step: 'any' } }}
                        value={payAmount}
                        onChange={(e) => setPayAmount(Number(e.target.value))}
                        required
                        fullWidth
                      />
                    </Grid>
                    <Grid size={{ xs: 12, sm: 6 }}>
                      <TextField
                        select
                        label="Phương thức"
                        size="small"
                        value={payMethod}
                        onChange={(e) => setPayMethod(e.target.value as PaymentMethod)}
                        fullWidth
                      >
                        {Object.entries(PAYMENT_METHOD_LABELS).map(([k, label]) => (
                          <MenuItem key={k} value={k}>
                            {label}
                          </MenuItem>
                        ))}
                      </TextField>
                    </Grid>
                    <Grid size={{ xs: 12, sm: 6 }}>
                      <TextField
                        label="Mã giao dịch / FT ngân hàng"
                        size="small"
                        value={payRef}
                        onChange={(e) => setPayRef(e.target.value)}
                        fullWidth
                      />
                    </Grid>
                    <Grid size={{ xs: 12, sm: 6 }}>
                      <TextField
                        label="Ghi chú"
                        size="small"
                        value={payNotes}
                        onChange={(e) => setPayNotes(e.target.value)}
                        fullWidth
                      />
                    </Grid>
                  </Grid>
                  <Box sx={{ mt: 1.5 }}>
                    <Button
                      type="submit"
                      variant="contained"
                      color="success"
                      size="small"
                      disabled={paymentMutation.isPending}
                    >
                      {paymentMutation.isPending ? 'Đang ghi nhận...' : 'Xác nhận đã thu tiền'}
                    </Button>
                  </Box>
                </Box>
              )}

              {/* Payment History */}
              <Box>
                <Divider sx={{ mb: 1.5 }} />
                <Typography variant="subtitle2" fontWeight={700} gutterBottom>
                  Lịch sử thanh toán ({payments.length})
                </Typography>
                {payments.length === 0 ? (
                  <Typography variant="caption" color="text.secondary">
                    Chưa có giao dịch thanh toán nào.
                  </Typography>
                ) : (
                  <Stack spacing={1}>
                    {payments.map((tx) => (
                      <Box
                        key={tx.id}
                        className="p-3 rounded-lg border border-slate-200 bg-white flex justify-between items-center"
                      >
                        <Box>
                          <Typography variant="body2" fontWeight={700} color="success.main">
                            + {formatVnd(tx.amount)}
                          </Typography>
                          <Typography variant="caption" color="text.secondary">
                            {PAYMENT_METHOD_LABELS[tx.paymentMethod] ?? tx.paymentMethod}
                            {tx.transactionRef ? ` • Ref: ${tx.transactionRef}` : ''} • Ghi nhận bởi{' '}
                            {tx.recordedByName}
                          </Typography>
                        </Box>
                        <Typography variant="caption" color="text.secondary">
                          {formatDateTime(tx.paidAt)}
                        </Typography>
                      </Box>
                    ))}
                  </Stack>
                )}
              </Box>
            </Stack>
          )}
        </Box>
      </Box>
    </Drawer>
  );
}
