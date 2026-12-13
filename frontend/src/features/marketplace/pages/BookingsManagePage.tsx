import CancelRoundedIcon from '@mui/icons-material/CancelRounded';
import CheckCircleRoundedIcon from '@mui/icons-material/CheckCircleRounded';
import EventAvailableRoundedIcon from '@mui/icons-material/EventAvailableRounded';
import LockClockRoundedIcon from '@mui/icons-material/LockClockRounded';
import PhoneRoundedIcon from '@mui/icons-material/PhoneRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Grid2 as Grid,
  MenuItem,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import { useState } from 'react';
import { useBuildingsQuery } from '@/features/buildings/hooks/useBuildings';
import {
  useCancelBookingMutation,
  useConfirmBookingMutation,
  useManageBookingsQuery,
} from '@/features/marketplace/hooks/useMarketplace';
import type {
  BookingStatus,
  BookingType,
  RoomBooking,
} from '@/features/marketplace/types/marketplace.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { AppTablePagination } from '@/shared/components/AppTablePagination';
import {
  BOOKING_STATUS_MAP,
  BOOKING_TYPE_LABELS,
  ROOM_STATUS_MAP,
} from '@/shared/constants/statusMaps';
import { useTablePagination } from '@/shared/hooks/useTablePagination';
import { formatDateTime, formatVnd } from '@/shared/utils/format';

export function BookingsManagePage() {
  const [buildingId, setBuildingId] = useState<string>('');
  const [statusFilter, setStatusFilter] = useState<BookingStatus | ''>('');
  const [typeFilter, setTypeFilter] = useState<BookingType | ''>('');

  const [confirmingBooking, setConfirmingBooking] = useState<RoomBooking | null>(null);
  const [holdDepositPaid, setHoldDepositPaid] = useState<number>(0);
  const [confirmNote, setConfirmNote] = useState('');

  const [cancellingBooking, setCancellingBooking] = useState<RoomBooking | null>(null);
  const [cancelReason, setCancelReason] = useState('');
  const [actionError, setActionError] = useState<string | null>(null);

  const { data: buildings = [] } = useBuildingsQuery();
  const {
    data: bookings = [],
    isLoading,
    error,
  } = useManageBookingsQuery({
    buildingId: buildingId || undefined,
    status: statusFilter || undefined,
    bookingType: typeFilter || undefined,
  });

  const confirmMutation = useConfirmBookingMutation();
  const cancelMutation = useCancelBookingMutation();

  const openConfirmDialog = (booking: RoomBooking) => {
    setActionError(null);
    setConfirmingBooking(booking);
    setHoldDepositPaid(booking.holdDepositAmount || 0);
    setConfirmNote('');
  };

  const openCancelDialog = (booking: RoomBooking) => {
    setActionError(null);
    setCancellingBooking(booking);
    setCancelReason('');
  };

  const handleConfirm = async () => {
    if (!confirmingBooking) return;
    setActionError(null);
    try {
      await confirmMutation.mutateAsync({
        bookingId: confirmingBooking.id,
        payload: {
          holdDepositPaid:
            confirmingBooking.bookingType === 'HOLD_DEPOSIT' ? Number(holdDepositPaid) || 0 : undefined,
          note: confirmNote.trim() || undefined,
        },
      });
      setConfirmingBooking(null);
    } catch (err) {
      setActionError(extractApiErrorMessage(err, 'Không thể xác nhận yêu cầu đặt phòng'));
    }
  };

  const handleCancel = async () => {
    if (!cancellingBooking) return;
    setActionError(null);
    try {
      await cancelMutation.mutateAsync({
        bookingId: cancellingBooking.id,
        payload: { reason: cancelReason.trim() || undefined },
      });
      setCancellingBooking(null);
    } catch (err) {
      setActionError(extractApiErrorMessage(err, 'Không thể hủy yêu cầu đặt phòng'));
    }
  };

  const pendingCount = bookings.filter((b) => b.status === 'PENDING').length;
  const activeHoldCount = bookings.filter(
    (b) => b.bookingType === 'HOLD_DEPOSIT' && (b.status === 'PENDING' || b.status === 'CONFIRMED'),
  ).length;
  const viewingCount = bookings.filter((b) => b.bookingType === 'VIEWING').length;
  const pagination = useTablePagination(bookings, 10);

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h5" fontWeight={700}>
          Quản lý Lịch hẹn xem &amp; Cọc giữ phòng
        </Typography>
        <Typography variant="body2" color="text.secondary">
          Xác nhận lịch hẹn xem phòng, xác nhận đã nhận tiền cọc giữ chỗ hoặc hủy yêu cầu để tự động mở
          lại phòng trống.
        </Typography>
      </Box>

      <Grid container spacing={2}>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Chờ xác nhận
              </Typography>
              <Typography variant="h4" fontWeight={700} color="warning.main">
                {pendingCount}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Đơn cọc giữ chỗ đang hiệu lực
              </Typography>
              <Typography variant="h4" fontWeight={700} color="primary.main">
                {activeHoldCount}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Tổng lịch hẹn xem phòng
              </Typography>
              <Typography variant="h4" fontWeight={700}>
                {viewingCount}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
      </Grid>

      <Card variant="outlined" sx={{ borderRadius: 3, p: 2 }}>
        <Grid container spacing={2}>
          <Grid size={{ xs: 12, sm: 4 }}>
            <TextField
              select
              size="small"
              label="Khu trọ"
              value={buildingId}
              onChange={(e) => setBuildingId(e.target.value)}
              fullWidth
            >
              <MenuItem value="">Tất cả khu trọ</MenuItem>
              {buildings.map((b) => (
                <MenuItem key={b.id} value={b.id}>
                  {b.name} ({b.code})
                </MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid size={{ xs: 12, sm: 4 }}>
            <TextField
              select
              size="small"
              label="Loại yêu cầu"
              value={typeFilter}
              onChange={(e) => setTypeFilter(e.target.value as BookingType | '')}
              fullWidth
            >
              <MenuItem value="">Tất cả loại</MenuItem>
              <MenuItem value="VIEWING">Đặt lịch xem phòng</MenuItem>
              <MenuItem value="HOLD_DEPOSIT">Đặt cọc giữ chỗ</MenuItem>
            </TextField>
          </Grid>
          <Grid size={{ xs: 12, sm: 4 }}>
            <TextField
              select
              size="small"
              label="Trạng thái"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value as BookingStatus | '')}
              fullWidth
            >
              <MenuItem value="">Tất cả trạng thái</MenuItem>
              {Object.entries(BOOKING_STATUS_MAP).map(([key, meta]) => (
                <MenuItem key={key} value={key}>
                  {meta.label}
                </MenuItem>
              ))}
            </TextField>
          </Grid>
        </Grid>
      </Card>

      {actionError && (
        <Alert severity="error" onClose={() => setActionError(null)}>
          {actionError}
        </Alert>
      )}
      {error && (
        <Alert severity="error">
          {extractApiErrorMessage(error, 'Không thể tải danh sách yêu cầu đặt phòng')}
        </Alert>
      )}

      {isLoading ? (
        <Box className="py-12 flex justify-center">
          <CircularProgress />
        </Box>
      ) : bookings.length === 0 ? (
        <Card variant="outlined" sx={{ borderRadius: 3, p: 5, textAlign: 'center' }}>
          <EventAvailableRoundedIcon sx={{ fontSize: 48, color: 'text.disabled', mb: 1 }} />
          <Typography variant="h6" fontWeight={700} gutterBottom>
            Chưa có yêu cầu xem phòng hoặc giữ chỗ nào
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Khi khách vãng lai đặt lịch xem hoặc cọc giữ phòng từ trang Marketplace công khai, yêu cầu
            sẽ hiển thị tại đây.
          </Typography>
        </Card>
      ) : (
        <TableContainer component={Card} variant="outlined" sx={{ borderRadius: 3 }}>
          <Table size="small">
            <TableHead sx={{ bgcolor: 'grey.50' }}>
              <TableRow>
                <TableCell>Khách hàng</TableCell>
                <TableCell>Khu trọ / Phòng</TableCell>
                <TableCell>Loại &amp; Thời gian</TableCell>
                <TableCell>Tiền cọc giữ chỗ</TableCell>
                <TableCell>Trạng thái</TableCell>
                <TableCell align="right">Thao tác</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {pagination.paginatedItems.map((booking) => {
                const statusMeta = BOOKING_STATUS_MAP[booking.status];
                const roomMeta = booking.roomStatus ? ROOM_STATUS_MAP[booking.roomStatus] : null;
                const isHold = booking.bookingType === 'HOLD_DEPOSIT';
                const canConfirm = booking.status === 'PENDING';
                const canCancel = booking.status === 'PENDING' || booking.status === 'CONFIRMED';

                return (
                  <TableRow key={booking.id} hover>
                    <TableCell>
                      <Typography variant="body2" fontWeight={700}>
                        {booking.guestName}
                      </Typography>
                      <Stack direction="row" spacing={0.5} alignItems="center">
                        <PhoneRoundedIcon sx={{ fontSize: 13, color: 'text.secondary' }} />
                        <Typography variant="caption" color="text.secondary">
                          {booking.guestPhone}
                          {booking.guestEmail ? ` • ${booking.guestEmail}` : ''}
                        </Typography>
                      </Stack>
                      {booking.guestNote && (
                        <Typography
                          variant="caption"
                          color="text.secondary"
                          display="block"
                          sx={{ mt: 0.25, maxWidth: 260 }}
                        >
                          {booking.guestNote}
                        </Typography>
                      )}
                    </TableCell>

                    <TableCell>
                      <Typography variant="body2" fontWeight={600}>
                        Phòng {booking.roomNumber}
                      </Typography>
                      <Typography variant="caption" color="text.secondary" display="block">
                        {booking.buildingName} ({booking.buildingCode})
                      </Typography>
                      {roomMeta && (
                        <Chip
                          size="small"
                          label={roomMeta.label}
                          color={roomMeta.color}
                          variant="outlined"
                          sx={{ mt: 0.5, height: 20, fontSize: 11 }}
                        />
                      )}
                    </TableCell>

                    <TableCell>
                      <Chip
                        size="small"
                        icon={
                          isHold ? (
                            <LockClockRoundedIcon sx={{ fontSize: 14 }} />
                          ) : (
                            <EventAvailableRoundedIcon sx={{ fontSize: 14 }} />
                          )
                        }
                        label={BOOKING_TYPE_LABELS[booking.bookingType] ?? booking.bookingType}
                        color={isHold ? 'warning' : 'info'}
                        variant="outlined"
                      />
                      <Typography variant="caption" color="text.secondary" display="block" sx={{ mt: 0.5 }}>
                        {isHold
                          ? `Hết hạn giữ: ${formatDateTime(booking.holdExpiresAt)}`
                          : `Hẹn xem: ${formatDateTime(booking.viewingScheduledAt)}`}
                      </Typography>
                    </TableCell>

                    <TableCell>
                      {isHold ? (
                        <Box>
                          <Typography variant="body2" fontWeight={600}>
                            Yêu cầu: {formatVnd(booking.holdDepositAmount)}
                          </Typography>
                          <Typography variant="caption" color="success.main">
                            Đã nhận: <strong>{formatVnd(booking.holdDepositPaid)}</strong>
                          </Typography>
                        </Box>
                      ) : (
                        <Typography variant="caption" color="text.secondary">
                          Không áp dụng
                        </Typography>
                      )}
                    </TableCell>

                    <TableCell>
                      <Chip
                        size="small"
                        label={statusMeta?.label ?? booking.status}
                        color={statusMeta?.color ?? 'default'}
                      />
                      {booking.confirmedAt && (
                        <Typography variant="caption" color="text.secondary" display="block" sx={{ mt: 0.5 }}>
                          XN: {formatDateTime(booking.confirmedAt)}
                        </Typography>
                      )}
                      {booking.cancelledReason && (
                        <Typography variant="caption" color="error.main" display="block" sx={{ mt: 0.5 }}>
                          Lý do: {booking.cancelledReason}
                        </Typography>
                      )}
                    </TableCell>

                    <TableCell align="right">
                      <Stack direction="row" spacing={0.75} justifyContent="flex-end">
                        {canConfirm && (
                          <Tooltip
                            title={isHold ? 'Xác nhận đã nhận tiền cọc giữ chỗ' : 'Xác nhận lịch hẹn xem phòng'}
                          >
                            <Button
                              size="small"
                              variant="contained"
                              color="success"
                              startIcon={<CheckCircleRoundedIcon />}
                              onClick={() => openConfirmDialog(booking)}
                            >
                              Xác nhận
                            </Button>
                          </Tooltip>
                        )}
                        {canCancel && (
                          <Tooltip title="Hủy yêu cầu">
                            <Button
                              size="small"
                              variant="outlined"
                              color="error"
                              startIcon={<CancelRoundedIcon />}
                              onClick={() => openCancelDialog(booking)}
                            >
                              Hủy
                            </Button>
                          </Tooltip>
                        )}
                      </Stack>
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
          <AppTablePagination
            count={pagination.totalCount}
            page={pagination.page}
            rowsPerPage={pagination.rowsPerPage}
            onPageChange={pagination.setPage}
            onRowsPerPageChange={pagination.setRowsPerPage}
          />
        </TableContainer>
      )}

      {/* Confirm Dialog */}
      <Dialog
        open={Boolean(confirmingBooking)}
        onClose={() => setConfirmingBooking(null)}
        maxWidth="xs"
        fullWidth
      >
        <DialogTitle>
          {confirmingBooking?.bookingType === 'HOLD_DEPOSIT'
            ? 'Xác nhận nhận cọc giữ chỗ'
            : 'Xác nhận lịch hẹn xem phòng'}
        </DialogTitle>
        <DialogContent dividers>
          <Stack spacing={2} sx={{ mt: 0.5 }}>
            <Typography variant="body2">
              Khách: <strong>{confirmingBooking?.guestName}</strong> ({confirmingBooking?.guestPhone})
              <br />
              Phòng: <strong>{confirmingBooking?.roomNumber}</strong> — {confirmingBooking?.buildingName}
            </Typography>

            {confirmingBooking?.bookingType === 'HOLD_DEPOSIT' && (
              <TextField
                label="Số tiền cọc thực nhận (VNĐ)"
                type="number"
                size="small"
                slotProps={{ htmlInput: { min: 0, step: 'any' } }}
                value={holdDepositPaid}
                onChange={(e) => setHoldDepositPaid(Number(e.target.value))}
                helperText="Sau khi xác nhận, thời hạn giữ chỗ sẽ được gia hạn thêm 48 giờ để lập hợp đồng."
                fullWidth
              />
            )}

            <TextField
              label="Ghi chú xác nhận (tùy chọn)"
              size="small"
              multiline
              minRows={2}
              value={confirmNote}
              onChange={(e) => setConfirmNote(e.target.value)}
              fullWidth
            />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setConfirmingBooking(null)}>Đóng</Button>
          <Button
            variant="contained"
            color="success"
            disabled={confirmMutation.isPending}
            onClick={handleConfirm}
          >
            {confirmMutation.isPending ? 'Đang xử lý...' : 'Xác nhận'}
          </Button>
        </DialogActions>
      </Dialog>

      {/* Cancel Dialog */}
      <Dialog
        open={Boolean(cancellingBooking)}
        onClose={() => setCancellingBooking(null)}
        maxWidth="xs"
        fullWidth
      >
        <DialogTitle>Hủy yêu cầu đặt phòng</DialogTitle>
        <DialogContent dividers>
          <Stack spacing={2} sx={{ mt: 0.5 }}>
            <Typography variant="body2">
              {cancellingBooking?.bookingType === 'HOLD_DEPOSIT'
                ? `Hủy đơn giữ chỗ phòng ${cancellingBooking?.roomNumber} sẽ tự động trả phòng về trạng thái Còn trống.`
                : `Bạn có chắc muốn hủy lịch hẹn xem phòng ${cancellingBooking?.roomNumber} của khách ${cancellingBooking?.guestName}?`}
            </Typography>
            <TextField
              label="Lý do hủy"
              placeholder="VD: Khách đổi lịch, không chuyển cọc đúng hạn..."
              size="small"
              multiline
              minRows={2}
              value={cancelReason}
              onChange={(e) => setCancelReason(e.target.value)}
              fullWidth
            />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setCancellingBooking(null)}>Đóng</Button>
          <Button
            variant="contained"
            color="error"
            disabled={cancelMutation.isPending}
            onClick={handleCancel}
          >
            {cancelMutation.isPending ? 'Đang hủy...' : 'Xác nhận hủy'}
          </Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}
