import DescriptionRoundedIcon from '@mui/icons-material/DescriptionRounded';
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Grid2 as Grid,
  MenuItem,
  Stack,
  Tab,
  Tabs,
  TextField,
  Typography,
} from '@mui/material';
import { useEffect, useMemo, useState, type FormEvent } from 'react';
import { useBuildingsQuery } from '@/features/buildings/hooks/useBuildings';
import { useCreateContractMutation } from '@/features/contracts/hooks/useContracts';
import type { CreateContractPayload } from '@/features/contracts/types/contract.types';
import { useManageBookingsQuery } from '@/features/marketplace/hooks/useMarketplace';
import { useBuildingRoomsQuery } from '@/features/rooms/hooks/useRooms';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { formatVnd } from '@/shared/utils/format';

interface CreateContractDialogProps {
  open: boolean;
  onClose: () => void;
}

function isoDateOffset(daysOffset: number): string {
  const date = new Date(Date.now() + daysOffset * 86_400_000);
  return date.toISOString().slice(0, 10);
}

export function CreateContractDialog({ open, onClose }: CreateContractDialogProps) {
  const [sourceMode, setSourceMode] = useState<'VACANT' | 'BOOKING'>('VACANT');
  const [buildingId, setBuildingId] = useState('');
  const [roomId, setRoomId] = useState('');
  const [bookingId, setBookingId] = useState('');

  const [tenantFullName, setTenantFullName] = useState('');
  const [tenantPhone, setTenantPhone] = useState('');
  const [tenantEmail, setTenantEmail] = useState('');
  const [tenantIdentityNumber, setTenantIdentityNumber] = useState('');
  const [tenantInitialPassword, setTenantInitialPassword] = useState('');
  const [startDate, setStartDate] = useState(() => isoDateOffset(0));
  const [endDate, setEndDate] = useState(() => isoDateOffset(365));
  const [monthlyRent, setMonthlyRent] = useState(3500000);
  const [depositAmount, setDepositAmount] = useState(3500000);
  const [paymentDay, setPaymentDay] = useState(5);
  const [termsNotes, setTermsNotes] = useState('');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const { data: buildings = [] } = useBuildingsQuery();
  const { data: rooms = [] } = useBuildingRoomsQuery(buildingId || null);
  const { data: holdBookings = [] } = useManageBookingsQuery({
    bookingType: 'HOLD_DEPOSIT',
  });

  const createMutation = useCreateContractMutation();

  const availableRooms = useMemo(
    () => rooms.filter((r) => r.status === 'AVAILABLE'),
    [rooms],
  );

  const convertibleBookings = useMemo(
    () => holdBookings.filter((b) => b.status === 'CONFIRMED' || b.status === 'PENDING'),
    [holdBookings],
  );

  const selectedBooking = useMemo(
    () => convertibleBookings.find((b) => b.id === bookingId) ?? null,
    [bookingId, convertibleBookings],
  );

  useEffect(() => {
    if (!open) return;
    setErrorMessage(null);
    if (!buildingId && buildings.length > 0) {
      setBuildingId(buildings[0].id);
    }
  }, [buildingId, buildings, open]);

  const handleSelectRoom = (nextRoomId: string) => {
    setRoomId(nextRoomId);
    const room = availableRooms.find((r) => r.id === nextRoomId);
    if (room) {
      setMonthlyRent(room.baseRent);
      setDepositAmount(room.defaultDeposit || room.baseRent);
    }
  };

  const handleSelectBooking = (nextBookingId: string) => {
    setBookingId(nextBookingId);
    const booking = convertibleBookings.find((b) => b.id === nextBookingId);
    if (booking) {
      setBuildingId(booking.buildingId);
      setRoomId(booking.roomId);
      setTenantFullName(booking.guestName);
      setTenantPhone(booking.guestPhone);
      setTenantEmail(booking.guestEmail ?? '');
      setMonthlyRent(booking.roomBaseRent);
      setDepositAmount(booking.roomBaseRent);
    }
  };

  const holdDeducted = selectedBooking
    ? selectedBooking.holdDepositPaid > 0
      ? selectedBooking.holdDepositPaid
      : selectedBooking.holdDepositAmount
    : 0;
  const remainingDepositDue = Math.max(0, (Number(depositAmount) || 0) - holdDeducted);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setErrorMessage(null);

    if (!roomId) {
      setErrorMessage('Vui lòng chọn phòng để lập hợp đồng');
      return;
    }

    const payload: CreateContractPayload = {
      roomId,
      bookingId: sourceMode === 'BOOKING' && bookingId ? bookingId : undefined,
      tenantFullName: tenantFullName.trim(),
      tenantPhone: tenantPhone.trim(),
      tenantEmail: tenantEmail.trim(),
      tenantIdentityNumber: tenantIdentityNumber.trim() || undefined,
      tenantInitialPassword: tenantInitialPassword.trim() || undefined,
      startDate,
      endDate,
      monthlyRent: Number(monthlyRent) || 0,
      depositAmount: Number(depositAmount) || 0,
      paymentDay: Number(paymentDay) || 5,
      termsNotes: termsNotes.trim() || undefined,
    };

    try {
      await createMutation.mutateAsync(payload);
      onClose();
    } catch (err) {
      setErrorMessage(extractApiErrorMessage(err, 'Không thể lập hợp đồng điện tử'));
    }
  };

  return (
    <Dialog open={open} onClose={createMutation.isPending ? undefined : onClose} maxWidth="md" fullWidth>
      <form onSubmit={handleSubmit}>
        <DialogTitle>
          <Stack direction="row" spacing={1.25} alignItems="center">
            <DescriptionRoundedIcon color="primary" />
            <span>Lập Hợp đồng thuê phòng điện tử</span>
          </Stack>
        </DialogTitle>

        <DialogContent dividers>
          <Stack spacing={2.5}>
            {errorMessage && <Alert severity="error">{errorMessage}</Alert>}

            <Tabs
              value={sourceMode}
              onChange={(_e, next) => {
                setSourceMode(next);
                setRoomId('');
                setBookingId('');
              }}
              sx={{ borderBottom: 1, borderColor: 'divider' }}
            >
              <Tab value="VACANT" label="Lập từ phòng trống" />
              <Tab
                value="BOOKING"
                label={`Chuyển đổi từ đơn Cọc giữ chỗ (${convertibleBookings.length})`}
              />
            </Tabs>

            {sourceMode === 'VACANT' ? (
              <Grid container spacing={2}>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    select
                    label="Chọn khu trọ"
                    size="small"
                    value={buildingId}
                    onChange={(e) => {
                      setBuildingId(e.target.value);
                      setRoomId('');
                    }}
                    required
                    fullWidth
                  >
                    {buildings.map((b) => (
                      <MenuItem key={b.id} value={b.id}>
                        {b.name} ({b.code})
                      </MenuItem>
                    ))}
                  </TextField>
                </Grid>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    select
                    label="Chọn phòng trống"
                    size="small"
                    value={roomId}
                    onChange={(e) => handleSelectRoom(e.target.value)}
                    required
                    fullWidth
                  >
                    {availableRooms.length === 0 ? (
                      <MenuItem disabled value="">
                        Không có phòng trống trong khu này
                      </MenuItem>
                    ) : (
                      availableRooms.map((r) => (
                        <MenuItem key={r.id} value={r.id}>
                          Phòng {r.roomNumber} (Tầng {r.floor} • {formatVnd(r.baseRent)})
                        </MenuItem>
                      ))
                    )}
                  </TextField>
                </Grid>
              </Grid>
            ) : (
              <Stack spacing={1.5}>
                <TextField
                  select
                  label="Chọn đơn Đặt cọc giữ chỗ"
                  size="small"
                  value={bookingId}
                  onChange={(e) => handleSelectBooking(e.target.value)}
                  required
                  fullWidth
                >
                  {convertibleBookings.length === 0 ? (
                    <MenuItem disabled value="">
                      Không có đơn cọc giữ chỗ nào đang chờ chuyển đổi
                    </MenuItem>
                  ) : (
                    convertibleBookings.map((b) => (
                      <MenuItem key={b.id} value={b.id}>
                        {b.buildingName} - Phòng {b.roomNumber} • {b.guestName} ({b.guestPhone}) • Cọc:{' '}
                        {formatVnd(b.holdDepositPaid > 0 ? b.holdDepositPaid : b.holdDepositAmount)}
                      </MenuItem>
                    ))
                  )}
                </TextField>

                {selectedBooking && (
                  <Alert severity="info">
                    Tự động khấu trừ tiền cọc giữ chỗ: <strong>{formatVnd(holdDeducted)}</strong> → Tiền
                    cọc hợp đồng còn phải thu thêm: <strong>{formatVnd(remainingDepositDue)}</strong>.
                  </Alert>
                )}
              </Stack>
            )}

            <Divider />

            <Box>
              <Typography variant="subtitle2" fontWeight={700} sx={{ mb: 1.5 }}>
                Thông tin Khách thuê chính (tự tạo tài khoản Tenant nếu chưa có)
              </Typography>
              <Grid container spacing={2}>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    label="Họ và tên khách thuê"
                    size="small"
                    value={tenantFullName}
                    onChange={(e) => setTenantFullName(e.target.value)}
                    required
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    label="Số điện thoại"
                    size="small"
                    placeholder="09xxxxxxxx"
                    value={tenantPhone}
                    onChange={(e) => setTenantPhone(e.target.value)}
                    required
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12, sm: 4 }}>
                  <TextField
                    label="Email khách thuê (nhận bản sao PDF)"
                    type="email"
                    size="small"
                    value={tenantEmail}
                    onChange={(e) => setTenantEmail(e.target.value)}
                    required
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12, sm: 4 }}>
                  <TextField
                    label="Số CCCD / CMND"
                    size="small"
                    value={tenantIdentityNumber}
                    onChange={(e) => setTenantIdentityNumber(e.target.value)}
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12, sm: 4 }}>
                  <TextField
                    label="Mật khẩu đăng nhập Tenant (tùy chọn)"
                    size="small"
                    placeholder="Mặc định = Số điện thoại"
                    value={tenantInitialPassword}
                    onChange={(e) => setTenantInitialPassword(e.target.value)}
                    fullWidth
                  />
                </Grid>
              </Grid>
            </Box>

            <Divider />

            <Box>
              <Typography variant="subtitle2" fontWeight={700} sx={{ mb: 1.5 }}>
                Thời hạn &amp; Tài chính hợp đồng
              </Typography>
              <Grid container spacing={2}>
                <Grid size={{ xs: 12, sm: 4 }}>
                  <TextField
                    label="Ngày bắt đầu"
                    type="date"
                    size="small"
                    slotProps={{ inputLabel: { shrink: true } }}
                    value={startDate}
                    onChange={(e) => setStartDate(e.target.value)}
                    required
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12, sm: 4 }}>
                  <TextField
                    label="Ngày kết thúc"
                    type="date"
                    size="small"
                    slotProps={{ inputLabel: { shrink: true } }}
                    value={endDate}
                    onChange={(e) => setEndDate(e.target.value)}
                    required
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12, sm: 4 }}>
                  <TextField
                    label="Ngày đóng tiền hàng tháng"
                    type="number"
                    size="small"
                    slotProps={{ htmlInput: { min: 1, max: 28 } }}
                    value={paymentDay}
                    onChange={(e) => setPaymentDay(Number(e.target.value))}
                    required
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    label="Giá thuê hàng tháng (VNĐ)"
                    type="number"
                    size="small"
                    slotProps={{ htmlInput: { min: 0, step: 100000 } }}
                    value={monthlyRent}
                    onChange={(e) => setMonthlyRent(Number(e.target.value))}
                    required
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    label="Tiền đặt cọc hợp đồng (VNĐ)"
                    type="number"
                    size="small"
                    slotProps={{ htmlInput: { min: 0, step: 100000 } }}
                    value={depositAmount}
                    onChange={(e) => setDepositAmount(Number(e.target.value))}
                    required
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12 }}>
                  <TextField
                    label="Điều khoản bổ sung / Ghi chú"
                    placeholder="Quy định giờ giấc, nuôi thú cưng, báo trước 30 ngày khi trả phòng..."
                    size="small"
                    multiline
                    minRows={2}
                    value={termsNotes}
                    onChange={(e) => setTermsNotes(e.target.value)}
                    fullWidth
                  />
                </Grid>
              </Grid>
            </Box>
          </Stack>
        </DialogContent>

        <DialogActions sx={{ px: 3, py: 2 }}>
          <Button onClick={onClose} disabled={createMutation.isPending}>
            Hủy
          </Button>
          <Button type="submit" variant="contained" disabled={createMutation.isPending}>
            {createMutation.isPending ? 'Đang tạo hợp đồng...' : 'Tạo hợp đồng chờ ký'}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
