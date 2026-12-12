import AccountBalanceRoundedIcon from '@mui/icons-material/AccountBalanceRounded';
import ApartmentRoundedIcon from '@mui/icons-material/ApartmentRounded';
import ArrowBackRoundedIcon from '@mui/icons-material/ArrowBackRounded';
import CheckCircleRoundedIcon from '@mui/icons-material/CheckCircleRounded';
import EventAvailableRoundedIcon from '@mui/icons-material/EventAvailableRounded';
import Inventory2RoundedIcon from '@mui/icons-material/Inventory2Rounded';
import LocationOnRoundedIcon from '@mui/icons-material/LocationOnRounded';
import LockClockRoundedIcon from '@mui/icons-material/LockClockRounded';
import PeopleAltRoundedIcon from '@mui/icons-material/PeopleAltRounded';
import SquareFootRoundedIcon from '@mui/icons-material/SquareFootRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Container,
  Divider,
  Grid2 as Grid,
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
import { useEffect, useState, type FormEvent } from 'react';
import { Link as RouterLink, useParams } from 'react-router-dom';
import {
  useCreatePublicBookingMutation,
  usePublicRoomDetailQuery,
} from '@/features/marketplace/hooks/useMarketplace';
import type { BookingType, RoomBooking } from '@/features/marketplace/types/marketplace.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import {
  ASSET_CATEGORY_LABELS,
  ASSET_CONDITION_MAP,
  PRICING_MODEL_LABELS,
  ROOM_STATUS_MAP,
} from '@/shared/constants/statusMaps';
import { formatDateTime, formatVnd } from '@/shared/utils/format';

function defaultViewingDateTimeLocal(): string {
  const date = new Date(Date.now() + 2 * 60 * 60 * 1000);
  date.setMinutes(0, 0, 0);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:00`;
}

export function PublicRoomDetailPage() {
  const { roomId } = useParams<{ roomId: string }>();
  const { data: room, isLoading, error } = usePublicRoomDetailQuery(roomId);
  const bookingMutation = useCreatePublicBookingMutation(roomId ?? '');

  const [selectedPhotoIdx, setSelectedPhotoIdx] = useState(0);
  const [bookingType, setBookingType] = useState<BookingType>('VIEWING');
  const [guestName, setGuestName] = useState('');
  const [guestPhone, setGuestPhone] = useState('');
  const [guestEmail, setGuestEmail] = useState('');
  const [guestNote, setGuestNote] = useState('');
  const [viewingDateTime, setViewingDateTime] = useState(defaultViewingDateTimeLocal);
  const [holdHours, setHoldHours] = useState(24);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [createdBooking, setCreatedBooking] = useState<RoomBooking | null>(null);

  useEffect(() => {
    setSelectedPhotoIdx(0);
    setCreatedBooking(null);
    setSubmitError(null);
  }, [roomId]);

  const handleSubmitBooking = async (event: FormEvent) => {
    event.preventDefault();
    if (!room) return;
    setSubmitError(null);

    try {
      const payload =
        bookingType === 'VIEWING'
          ? {
              bookingType,
              guestName: guestName.trim(),
              guestPhone: guestPhone.trim(),
              guestEmail: guestEmail.trim() || undefined,
              guestNote: guestNote.trim() || undefined,
              viewingScheduledAt: new Date(viewingDateTime).toISOString(),
            }
          : {
              bookingType,
              guestName: guestName.trim(),
              guestPhone: guestPhone.trim(),
              guestEmail: guestEmail.trim() || undefined,
              guestNote: guestNote.trim() || undefined,
              holdDepositAmount: room.suggestedHoldDeposit,
              holdHours,
            };

      const result = await bookingMutation.mutateAsync(payload);
      setCreatedBooking(result);
    } catch (err) {
      setSubmitError(extractApiErrorMessage(err, 'Không thể gửi yêu cầu đặt phòng'));
    }
  };

  if (isLoading) {
    return (
      <Container maxWidth="lg" className="py-16 flex justify-center">
        <CircularProgress />
      </Container>
    );
  }

  if (error || !room) {
    return (
      <Container maxWidth="md" className="py-12">
        <Alert severity="error" sx={{ mb: 2 }}>
          {extractApiErrorMessage(error, 'Không tìm thấy thông tin phòng trọ')}
        </Alert>
        <Button component={RouterLink} to="/" startIcon={<ArrowBackRoundedIcon />}>
          Quay lại danh sách phòng
        </Button>
      </Container>
    );
  }

  const statusMeta = ROOM_STATUS_MAP[room.status];
  const canHoldDeposit = room.status === 'AVAILABLE';
  const activePhoto = room.photos[selectedPhotoIdx] ?? room.photos[0] ?? null;
  const pageTitle = room.listingTitle || `${room.buildingName} — Phòng ${room.roomNumber}`;

  return (
    <Container maxWidth="lg" className="py-6 sm:py-8">
      <Button
        component={RouterLink}
        to="/"
        size="small"
        startIcon={<ArrowBackRoundedIcon />}
        sx={{ mb: 2 }}
      >
        Quay lại tìm phòng
      </Button>

      <Grid container spacing={3}>
        {/* LEFT COLUMN: GALLERY + ROOM INFO + SERVICES + ASSETS */}
        <Grid size={{ xs: 12, lg: 8 }}>
          <Stack spacing={3}>
            {/* Photo Gallery */}
            <Card variant="outlined" sx={{ borderRadius: 3, overflow: 'hidden' }}>
              <Box className="relative bg-slate-200" sx={{ height: { xs: 250, sm: 400 } }}>
                {activePhoto ? (
                  <Box
                    component="img"
                    src={activePhoto}
                    alt={pageTitle}
                    sx={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }}
                  />
                ) : (
                  <Box className="w-full h-full flex flex-col items-center justify-center text-slate-400">
                    <ApartmentRoundedIcon sx={{ fontSize: 56 }} />
                    <Typography variant="body2">Chủ trọ chưa tải ảnh phòng</Typography>
                  </Box>
                )}
                <Chip
                  label={statusMeta?.label ?? room.status}
                  color={statusMeta?.color ?? 'default'}
                  sx={{ position: 'absolute', top: 14, left: 14, fontWeight: 700 }}
                />
              </Box>

              {room.photos.length > 1 && (
                <Stack
                  direction="row"
                  spacing={1}
                  sx={{ p: 1.5, overflowX: 'auto', bgcolor: 'grey.50' }}
                >
                  {room.photos.map((url, idx) => (
                    <Box
                      key={url}
                      component="img"
                      src={url}
                      alt={`Ảnh ${idx + 1}`}
                      onClick={() => setSelectedPhotoIdx(idx)}
                      sx={{
                        width: 84,
                        height: 60,
                        borderRadius: 1.5,
                        objectFit: 'cover',
                        cursor: 'pointer',
                        flexShrink: 0,
                        border: idx === selectedPhotoIdx ? '2.5px solid #059669' : '2px solid transparent',
                        opacity: idx === selectedPhotoIdx ? 1 : 0.72,
                      }}
                    />
                  ))}
                </Stack>
              )}
            </Card>

            {/* Title & Core Specs */}
            <Card variant="outlined" sx={{ borderRadius: 3 }}>
              <CardContent className="p-5">
                <Stack spacing={1.5}>
                  <Stack direction="row" spacing={1} alignItems="center" flexWrap="wrap">
                    <Chip label={room.buildingName} size="small" color="primary" variant="outlined" />
                    <Chip label={`Phòng ${room.roomNumber}`} size="small" variant="outlined" />
                    <Chip label={`Tầng ${room.floor}/${room.totalFloors}`} size="small" variant="outlined" />
                  </Stack>

                  <Typography variant="h5" fontWeight={800}>
                    {pageTitle}
                  </Typography>

                  <Stack direction="row" spacing={0.5} alignItems="center">
                    <LocationOnRoundedIcon fontSize="small" color="action" />
                    <Typography variant="body2" color="text.secondary">
                      {[room.address, room.ward, room.district, room.city].filter(Boolean).join(', ')}
                    </Typography>
                  </Stack>

                  <Divider />

                  <Grid container spacing={2}>
                    <Grid size={{ xs: 6, sm: 3 }}>
                      <Typography variant="caption" color="text.secondary">
                        Giá thuê tháng
                      </Typography>
                      <Typography variant="h6" fontWeight={800} color="primary.main">
                        {formatVnd(room.baseRent)}
                      </Typography>
                    </Grid>
                    <Grid size={{ xs: 6, sm: 3 }}>
                      <Typography variant="caption" color="text.secondary">
                        Tiền cọc hợp đồng
                      </Typography>
                      <Typography variant="subtitle1" fontWeight={700}>
                        {formatVnd(room.defaultDeposit)}
                      </Typography>
                    </Grid>
                    <Grid size={{ xs: 6, sm: 3 }}>
                      <Typography variant="caption" color="text.secondary">
                        Diện tích
                      </Typography>
                      <Stack direction="row" spacing={0.5} alignItems="center">
                        <SquareFootRoundedIcon fontSize="small" color="action" />
                        <Typography variant="subtitle1" fontWeight={700}>
                          {room.areaSqm} m²
                        </Typography>
                      </Stack>
                    </Grid>
                    <Grid size={{ xs: 6, sm: 3 }}>
                      <Typography variant="caption" color="text.secondary">
                        Số người tối đa
                      </Typography>
                      <Stack direction="row" spacing={0.5} alignItems="center">
                        <PeopleAltRoundedIcon fontSize="small" color="action" />
                        <Typography variant="subtitle1" fontWeight={700}>
                          {room.maxOccupants} người
                        </Typography>
                      </Stack>
                    </Grid>
                  </Grid>

                  {room.amenities.length > 0 && (
                    <>
                      <Divider />
                      <Box>
                        <Typography variant="subtitle2" fontWeight={700} gutterBottom>
                          Tiện ích phòng
                        </Typography>
                        <Stack direction="row" spacing={1} flexWrap="wrap" useFlexGap>
                          {room.amenities.map((item) => (
                            <Chip key={item} label={item} size="small" color="success" variant="outlined" />
                          ))}
                        </Stack>
                      </Box>
                    </>
                  )}

                  {(room.description || room.buildingDescription) && (
                    <>
                      <Divider />
                      <Box>
                        <Typography variant="subtitle2" fontWeight={700} gutterBottom>
                          Mô tả chi tiết
                        </Typography>
                        {room.description && (
                          <Typography variant="body2" color="text.secondary" sx={{ whiteSpace: 'pre-line' }}>
                            {room.description}
                          </Typography>
                        )}
                        {room.buildingDescription && (
                          <Typography
                            variant="body2"
                            color="text.secondary"
                            sx={{ mt: 1, whiteSpace: 'pre-line' }}
                          >
                            <strong>Về khu trọ:</strong> {room.buildingDescription}
                          </Typography>
                        )}
                      </Box>
                    </>
                  )}
                </Stack>
              </CardContent>
            </Card>

            {/* Transparent Service Pricing */}
            <Card variant="outlined" sx={{ borderRadius: 3 }}>
              <CardContent className="p-5">
                <Typography variant="subtitle1" fontWeight={700} gutterBottom>
                  Bảng giá điện, nước &amp; dịch vụ minh bạch
                </Typography>
                {room.services.length === 0 ? (
                  <Typography variant="body2" color="text.secondary">
                    Liên hệ Chủ trọ để biết chi tiết phí dịch vụ.
                  </Typography>
                ) : (
                  <TableContainer>
                    <Table size="small">
                      <TableHead>
                        <TableRow>
                          <TableCell>Dịch vụ</TableCell>
                          <TableCell>Cách tính</TableCell>
                          <TableCell align="right">Đơn giá</TableCell>
                        </TableRow>
                      </TableHead>
                      <TableBody>
                        {room.services.map((svc) => (
                          <TableRow key={svc.id}>
                            <TableCell>
                              <Typography variant="body2" fontWeight={600}>
                                {svc.name}
                              </Typography>
                            </TableCell>
                            <TableCell>
                              <Typography variant="caption" color="text.secondary">
                                {PRICING_MODEL_LABELS[svc.pricingModel] ?? svc.pricingModel}
                              </Typography>
                            </TableCell>
                            <TableCell align="right">
                              {svc.pricingModel === 'TIERED' && svc.tierRules ? (
                                <Stack spacing={0.25} alignItems="flex-end">
                                  {svc.tierRules.map((t, i) => (
                                    <Typography key={i} variant="caption">
                                      {t.fromUsage}–{t.toUsage ?? '∞'} {svc.unitLabel}:{' '}
                                      <strong>{formatVnd(t.unitPrice)}</strong>
                                    </Typography>
                                  ))}
                                </Stack>
                              ) : (
                                <Typography variant="body2" fontWeight={600}>
                                  {formatVnd(svc.unitPrice)} / {svc.unitLabel}
                                </Typography>
                              )}
                            </TableCell>
                          </TableRow>
                        ))}
                      </TableBody>
                    </Table>
                  </TableContainer>
                )}
              </CardContent>
            </Card>

            {/* Handover Assets */}
            {room.assets.length > 0 && (
              <Card variant="outlined" sx={{ borderRadius: 3 }}>
                <CardContent className="p-5">
                  <Stack direction="row" spacing={1} alignItems="center" sx={{ mb: 1.5 }}>
                    <Inventory2RoundedIcon fontSize="small" color="primary" />
                    <Typography variant="subtitle1" fontWeight={700}>
                      Tài sản bàn giao kèm phòng ({room.assets.length})
                    </Typography>
                  </Stack>
                  <Stack direction="row" spacing={1} flexWrap="wrap" useFlexGap>
                    {room.assets.map((asset) => {
                      const cond = ASSET_CONDITION_MAP[asset.condition];
                      return (
                        <Chip
                          key={asset.id}
                          variant="outlined"
                          label={`${asset.name} (x${asset.quantity}) • ${
                            ASSET_CATEGORY_LABELS[asset.category] ?? asset.category
                          } • ${cond?.label ?? asset.condition}`}
                        />
                      );
                    })}
                  </Stack>
                </CardContent>
              </Card>
            )}
          </Stack>
        </Grid>

        {/* RIGHT COLUMN: BOOKING CARD (VIEWING / HOLD_DEPOSIT) */}
        <Grid size={{ xs: 12, lg: 4 }}>
          <Card
            variant="outlined"
            sx={{ borderRadius: 3, position: { lg: 'sticky' }, top: { lg: 84 } }}
          >
            <CardContent className="p-5">
              {createdBooking ? (
                <Stack spacing={2}>
                  <Stack direction="row" spacing={1} alignItems="center" color="success.main">
                    <CheckCircleRoundedIcon />
                    <Typography variant="subtitle1" fontWeight={700}>
                      {createdBooking.bookingType === 'HOLD_DEPOSIT'
                        ? 'Đã khóa giữ chỗ phòng thành công!'
                        : 'Đã gửi lịch hẹn xem phòng!'}
                    </Typography>
                  </Stack>

                  <Alert severity="success">
                    {createdBooking.bookingType === 'HOLD_DEPOSIT'
                      ? `Phòng ${createdBooking.roomNumber} đang được tạm giữ cho bạn đến ${formatDateTime(
                          createdBooking.holdExpiresAt,
                        )}. Vui lòng chuyển khoản cọc giữ chỗ để Chủ trọ xác nhận.`
                      : `Lịch hẹn xem phòng ${createdBooking.roomNumber} lúc ${formatDateTime(
                          createdBooking.viewingScheduledAt,
                        )} đã được gửi tới Chủ trọ.`}
                  </Alert>

                  {createdBooking.bookingType === 'HOLD_DEPOSIT' && (
                    <Box className="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200">
                      <Stack direction="row" spacing={0.75} alignItems="center" sx={{ mb: 1 }}>
                        <AccountBalanceRoundedIcon fontSize="small" color="primary" />
                        <Typography variant="subtitle2" fontWeight={700}>
                          Thông tin chuyển khoản cọc giữ chỗ
                        </Typography>
                      </Stack>
                      <Typography variant="body2">
                        Số tiền: <strong>{formatVnd(createdBooking.holdDepositAmount)}</strong>
                      </Typography>
                      {room.bankCode && room.bankAccountNumber ? (
                        <>
                          <Typography variant="body2">
                            Ngân hàng: <strong>{room.bankCode}</strong>
                          </Typography>
                          <Typography variant="body2">
                            Số tài khoản: <strong>{room.bankAccountNumber}</strong>
                          </Typography>
                          {room.bankAccountName && (
                            <Typography variant="body2">
                              Chủ TK: <strong>{room.bankAccountName}</strong>
                            </Typography>
                          )}
                        </>
                      ) : (
                        <Typography variant="caption" color="text.secondary">
                          Chủ trọ sẽ liên hệ số {createdBooking.guestPhone} để cung cấp tài khoản nhận cọc.
                        </Typography>
                      )}
                      <Typography variant="caption" color="text.secondary" display="block" sx={{ mt: 1 }}>
                        Nội dung CK: <strong>GIUCHO {room.buildingCode} {room.roomNumber} {createdBooking.guestPhone}</strong>
                      </Typography>
                    </Box>
                  )}

                  <Button variant="outlined" fullWidth onClick={() => setCreatedBooking(null)}>
                    Gửi yêu cầu khác
                  </Button>
                </Stack>
              ) : (
                <Stack spacing={2}>
                  <Typography variant="subtitle1" fontWeight={700}>
                    Đặt lịch xem hoặc Cọc giữ phòng
                  </Typography>

                  <Tabs
                    value={bookingType}
                    onChange={(_e, next) => {
                      setBookingType(next);
                      setSubmitError(null);
                    }}
                    variant="fullWidth"
                    sx={{ borderBottom: 1, borderColor: 'divider' }}
                  >
                    <Tab
                      value="VIEWING"
                      icon={<EventAvailableRoundedIcon fontSize="small" />}
                      iconPosition="start"
                      label="Xem phòng"
                    />
                    <Tab
                      value="HOLD_DEPOSIT"
                      icon={<LockClockRoundedIcon fontSize="small" />}
                      iconPosition="start"
                      label="Cọc giữ chỗ"
                      disabled={!canHoldDeposit}
                    />
                  </Tabs>

                  {!canHoldDeposit && (
                    <Alert severity="warning">
                      Phòng hiện đang ở trạng thái <strong>{statusMeta?.label}</strong> nên tạm thời không
                      thể đặt cọc giữ chỗ mới. Bạn vẫn có thể đặt lịch xem dự phòng.
                    </Alert>
                  )}

                  {submitError && <Alert severity="error">{submitError}</Alert>}

                  <Box component="form" onSubmit={handleSubmitBooking}>
                    <Stack spacing={1.75}>
                      <TextField
                        label="Họ và tên của bạn"
                        size="small"
                        value={guestName}
                        onChange={(e) => setGuestName(e.target.value)}
                        required
                        fullWidth
                      />
                      <TextField
                        label="Số điện thoại liên hệ"
                        placeholder="09xxxxxxxx"
                        size="small"
                        value={guestPhone}
                        onChange={(e) => setGuestPhone(e.target.value)}
                        required
                        fullWidth
                      />
                      <TextField
                        label="Email (tùy chọn)"
                        type="email"
                        size="small"
                        value={guestEmail}
                        onChange={(e) => setGuestEmail(e.target.value)}
                        fullWidth
                      />

                      {bookingType === 'VIEWING' ? (
                        <TextField
                          label="Thời gian dự kiến xem phòng"
                          type="datetime-local"
                          size="small"
                          value={viewingDateTime}
                          onChange={(e) => setViewingDateTime(e.target.value)}
                          slotProps={{ inputLabel: { shrink: true } }}
                          required
                          fullWidth
                        />
                      ) : (
                        <Box className="p-3 rounded-xl bg-amber-50 border border-amber-200">
                          <Typography variant="body2" fontWeight={700}>
                            Tiền cọc giữ chỗ đề xuất: {formatVnd(room.suggestedHoldDeposit)}
                          </Typography>
                          <Typography variant="caption" color="text.secondary" display="block" sx={{ mt: 0.5 }}>
                            Phòng sẽ được khóa ngay (chống đặt trùng) trong {holdHours} giờ để chờ bạn chuyển
                            khoản. Nếu quá hạn chưa xác nhận, hệ thống sẽ tự động mở lại phòng.
                          </Typography>
                          <TextField
                            label="Thời gian giữ chỗ (giờ)"
                            type="number"
                            size="small"
                            slotProps={{ htmlInput: { min: 1, max: 72 } }}
                            value={holdHours}
                            onChange={(e) => setHoldHours(Number(e.target.value) || 24)}
                            sx={{ mt: 1.5, bgcolor: 'white' }}
                            fullWidth
                          />
                        </Box>
                      )}

                      <TextField
                        label="Ghi chú cho Chủ trọ"
                        placeholder="Số người ở, ngày dự kiến dọn vào..."
                        size="small"
                        multiline
                        minRows={2}
                        value={guestNote}
                        onChange={(e) => setGuestNote(e.target.value)}
                        fullWidth
                      />

                      <Button
                        type="submit"
                        variant="contained"
                        size="large"
                        fullWidth
                        disabled={bookingMutation.isPending || (bookingType === 'HOLD_DEPOSIT' && !canHoldDeposit)}
                      >
                        {bookingMutation.isPending
                          ? 'Đang xử lý...'
                          : bookingType === 'HOLD_DEPOSIT'
                            ? `Xác nhận giữ chỗ (${formatVnd(room.suggestedHoldDeposit)})`
                            : 'Gửi yêu cầu hẹn xem phòng'}
                      </Button>
                    </Stack>
                  </Box>
                </Stack>
              )}
            </CardContent>
          </Card>
        </Grid>
      </Grid>
    </Container>
  );
}
