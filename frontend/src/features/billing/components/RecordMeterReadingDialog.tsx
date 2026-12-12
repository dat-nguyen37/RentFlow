import CameraAltRoundedIcon from '@mui/icons-material/CameraAltRounded';
import SpeedRoundedIcon from '@mui/icons-material/SpeedRounded';
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Grid2 as Grid,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useEffect, useMemo, useState, type ChangeEvent, type FormEvent } from 'react';
import { billingApi } from '@/features/billing/api/billing.api';
import { useRecordMeterReadingMutation } from '@/features/billing/hooks/useBilling';
import { useBuildingServicesQuery } from '@/features/buildings/hooks/useBuildings';
import { useBuildingRoomsQuery } from '@/features/rooms/hooks/useRooms';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { compressImageFile } from '@/shared/utils/imageCompression';

interface RecordMeterReadingDialogProps {
  open: boolean;
  buildingId: string;
  billingMonth: string;
  onClose: () => void;
}

export function RecordMeterReadingDialog({
  open,
  buildingId,
  billingMonth,
  onClose,
}: RecordMeterReadingDialogProps) {
  const [roomId, setRoomId] = useState('');
  const [serviceConfigId, setServiceConfigId] = useState('');
  const [previousIndex, setPreviousIndex] = useState<number>(0);
  const [currentIndex, setCurrentIndex] = useState<number>(0);
  const [photoKey, setPhotoKey] = useState('');
  const [photoPreviewUrl, setPhotoPreviewUrl] = useState<string | null>(null);
  const [notes, setNotes] = useState('');
  const [isUploadingPhoto, setIsUploadingPhoto] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const { data: rooms = [] } = useBuildingRoomsQuery(buildingId || null);
  const { data: services = [] } = useBuildingServicesQuery(buildingId || null);
  const recordMutation = useRecordMeterReadingMutation();

  const meteredServices = useMemo(
    () =>
      services.filter(
        (s) => s.isActive && (s.pricingModel === 'METER' || s.pricingModel === 'TIERED'),
      ),
    [services],
  );

  useEffect(() => {
    if (!open) return;
    setErrorMessage(null);
    setPhotoKey('');
    setPhotoPreviewUrl(null);
    setNotes('');
    if (!roomId && rooms.length > 0) {
      setRoomId(rooms[0].id);
    }
    if (!serviceConfigId && meteredServices.length > 0) {
      setServiceConfigId(meteredServices[0].id);
    }
  }, [meteredServices, open, roomId, rooms, serviceConfigId]);

  useEffect(() => {
    if (!open || !roomId || !serviceConfigId || !billingMonth) return;
    let cancelled = false;
    billingApi
      .suggestPreviousIndex({ roomId, serviceConfigId, billingMonth })
      .then((prev) => {
        if (!cancelled) {
          setPreviousIndex(prev);
          setCurrentIndex(prev);
        }
      })
      .catch(() => {
        // Ignore suggestion failure
      });
    return () => {
      cancelled = true;
    };
  }, [billingMonth, open, roomId, serviceConfigId]);

  const handleUploadPhoto = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    if (!file || !roomId) return;
    setErrorMessage(null);
    setIsUploadingPhoto(true);
    try {
      const compressed = await compressImageFile(file, { maxWidthOrHeight: 1400, quality: 0.82 });
      const presigned = await billingApi.presignMeterPhoto(roomId, {
        fileName: compressed.name,
        contentType: compressed.type || 'image/jpeg',
      });
      const putRes = await fetch(presigned.uploadUrl, {
        method: 'PUT',
        headers: { 'Content-Type': compressed.type || 'image/jpeg' },
        body: compressed,
      });
      if (!putRes.ok) {
        throw new Error(`Tải ảnh công tơ lên MinIO thất bại (HTTP ${putRes.status})`);
      }
      setPhotoKey(presigned.objectKey);
      setPhotoPreviewUrl(URL.createObjectURL(compressed));
    } catch (err) {
      setErrorMessage(extractApiErrorMessage(err, 'Không thể tải ảnh chụp công tơ'));
    } finally {
      setIsUploadingPhoto(false);
      event.target.value = '';
    }
  };

  const usage = Math.max(0, (Number(currentIndex) || 0) - (Number(previousIndex) || 0));
  const isInvalidIndex = Number(currentIndex) < Number(previousIndex);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setErrorMessage(null);
    if (!photoKey) {
      setErrorMessage('Bắt buộc tải lên ảnh chụp công tơ để minh bạch với khách thuê');
      return;
    }
    if (isInvalidIndex) {
      setErrorMessage('Chỉ số mới không được nhỏ hơn chỉ số cũ');
      return;
    }

    try {
      await recordMutation.mutateAsync({
        roomId,
        serviceConfigId,
        billingMonth,
        previousIndex: Number(previousIndex) || 0,
        currentIndex: Number(currentIndex) || 0,
        photoKey,
        notes: notes.trim() || undefined,
      });
      onClose();
    } catch (err) {
      setErrorMessage(extractApiErrorMessage(err, 'Không thể lưu chỉ số công tơ'));
    }
  };

  return (
    <Dialog open={open} onClose={recordMutation.isPending ? undefined : onClose} maxWidth="sm" fullWidth>
      <form onSubmit={handleSubmit}>
        <DialogTitle>
          <Stack direction="row" spacing={1} alignItems="center">
            <SpeedRoundedIcon color="primary" />
            <span>Chốt chỉ số điện nước — Kỳ {billingMonth}</span>
          </Stack>
        </DialogTitle>

        <DialogContent dividers>
          <Stack spacing={2} sx={{ mt: 0.5 }}>
            {errorMessage && <Alert severity="error">{errorMessage}</Alert>}
            {meteredServices.length === 0 && (
              <Alert severity="warning">
                Khu trọ này chưa cấu hình dịch vụ tính theo Công tơ (METER) hoặc Bậc thang (TIERED).
              </Alert>
            )}

            <Grid container spacing={2}>
              <Grid size={{ xs: 12, sm: 6 }}>
                <TextField
                  select
                  label="Phòng trọ"
                  size="small"
                  value={roomId}
                  onChange={(e) => setRoomId(e.target.value)}
                  required
                  fullWidth
                >
                  {rooms.map((r) => (
                    <MenuItem key={r.id} value={r.id}>
                      Phòng {r.roomNumber} (Tầng {r.floor})
                    </MenuItem>
                  ))}
                </TextField>
              </Grid>
              <Grid size={{ xs: 12, sm: 6 }}>
                <TextField
                  select
                  label="Loại đồng hồ"
                  size="small"
                  value={serviceConfigId}
                  onChange={(e) => setServiceConfigId(e.target.value)}
                  required
                  fullWidth
                >
                  {meteredServices.map((s) => (
                    <MenuItem key={s.id} value={s.id}>
                      {s.name} ({s.unitLabel})
                    </MenuItem>
                  ))}
                </TextField>
              </Grid>

              <Grid size={{ xs: 12, sm: 6 }}>
                <TextField
                  label="Chỉ số cũ"
                  type="number"
                  size="small"
                  slotProps={{ htmlInput: { min: 0, step: 'any' } }}
                  value={previousIndex}
                  onChange={(e) => setPreviousIndex(Number(e.target.value))}
                  required
                  fullWidth
                />
              </Grid>
              <Grid size={{ xs: 12, sm: 6 }}>
                <TextField
                  label="Chỉ số mới"
                  type="number"
                  size="small"
                  error={isInvalidIndex}
                  helperText={isInvalidIndex ? 'Số mới phải ≥ số cũ' : `Tiêu thụ: ${usage.toFixed(1)}`}
                  slotProps={{ htmlInput: { min: 0, step: 'any' } }}
                  value={currentIndex}
                  onChange={(e) => setCurrentIndex(Number(e.target.value))}
                  required
                  fullWidth
                />
              </Grid>
            </Grid>

            <Box className="p-3.5 rounded-xl bg-slate-50 border border-dashed border-slate-300 text-center">
              <CameraAltRoundedIcon color="primary" sx={{ fontSize: 30, mb: 0.5 }} />
              <Typography variant="body2" fontWeight={700}>
                Ảnh chụp mặt công tơ (Bắt buộc)
              </Typography>
              <Typography variant="caption" color="text.secondary" display="block" sx={{ mb: 1.5 }}>
                Tự động nén ảnh trước khi tải lên MinIO qua Presigned URL.
              </Typography>
              <Button
                component="label"
                variant="outlined"
                size="small"
                disabled={!roomId || isUploadingPhoto}
              >
                {isUploadingPhoto ? 'Đang tải ảnh...' : photoKey ? 'Chọn ảnh khác' : 'Tải ảnh công tơ'}
                <input
                  type="file"
                  hidden
                  accept="image/jpeg,image/png,image/webp"
                  onChange={handleUploadPhoto}
                />
              </Button>

              {photoPreviewUrl && (
                <Box sx={{ mt: 1.5 }}>
                  <Box
                    component="img"
                    src={photoPreviewUrl}
                    alt="Ảnh công tơ"
                    sx={{ maxHeight: 160, borderRadius: 2, mx: 'auto', objectFit: 'cover' }}
                  />
                </Box>
              )}
            </Box>

            <TextField
              label="Ghi chú (tùy chọn)"
              size="small"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              fullWidth
            />
          </Stack>
        </DialogContent>

        <DialogActions sx={{ px: 3, py: 1.5 }}>
          <Button onClick={onClose} disabled={recordMutation.isPending}>
            Hủy
          </Button>
          <Button
            type="submit"
            variant="contained"
            disabled={recordMutation.isPending || isUploadingPhoto || isInvalidIndex || !photoKey}
          >
            {recordMutation.isPending ? 'Đang lưu...' : 'Lưu chỉ số chốt'}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
