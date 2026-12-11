import MeetingRoomRoundedIcon from '@mui/icons-material/MeetingRoomRounded';
import {
  Alert,
  Autocomplete,
  Button,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControlLabel,
  Grid2 as Grid,
  MenuItem,
  Stack,
  Switch,
  TextField,
  Typography,
} from '@mui/material';
import { useEffect, useState, type FormEvent } from 'react';
import { useCreateRoomMutation, useUpdateRoomMutation } from '@/features/rooms/hooks/useRooms';
import type { Room, RoomPayload, RoomStatus } from '@/features/rooms/types/room.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { ROOM_AMENITY_SUGGESTIONS, ROOM_STATUS_MAP } from '@/shared/constants/statusMaps';

interface RoomFormDialogProps {
  open: boolean;
  buildingId: string;
  totalFloors: number;
  room: Room | null;
  onClose: () => void;
}

const DEFAULT_FORM: RoomPayload = {
  roomNumber: '',
  floor: 1,
  areaSqm: 22,
  baseRent: 3500000,
  defaultDeposit: 3500000,
  maxOccupants: 2,
  status: 'AVAILABLE',
  isListed: false,
  listingTitle: '',
  description: '',
  amenities: ['Máy lạnh', 'Nóng lạnh'],
};

export function RoomFormDialog({
  open,
  buildingId,
  totalFloors,
  room,
  onClose,
}: RoomFormDialogProps) {
  const [form, setForm] = useState<RoomPayload>(DEFAULT_FORM);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const createMutation = useCreateRoomMutation(buildingId);
  const updateMutation = useUpdateRoomMutation(buildingId);
  const isEdit = Boolean(room);
  const isSubmitting = createMutation.isPending || updateMutation.isPending;

  useEffect(() => {
    if (!open) return;
    setErrorMessage(null);
    if (room) {
      setForm({
        roomNumber: room.roomNumber,
        floor: room.floor,
        areaSqm: room.areaSqm,
        baseRent: room.baseRent,
        defaultDeposit: room.defaultDeposit,
        maxOccupants: room.maxOccupants,
        status: room.status,
        isListed: room.isListed,
        listingTitle: room.listingTitle ?? '',
        description: room.description ?? '',
        amenities: room.amenities ?? [],
      });
    } else {
      setForm(DEFAULT_FORM);
    }
  }, [open, room]);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setErrorMessage(null);

    const payload: RoomPayload = {
      ...form,
      floor: Number(form.floor) || 1,
      areaSqm: Number(form.areaSqm) || 1,
      baseRent: Number(form.baseRent) || 0,
      defaultDeposit: Number(form.defaultDeposit) || 0,
      maxOccupants: Number(form.maxOccupants) || 1,
    };

    try {
      if (room) {
        await updateMutation.mutateAsync({ roomId: room.id, payload });
      } else {
        await createMutation.mutateAsync(payload);
      }
      onClose();
    } catch (err) {
      setErrorMessage(extractApiErrorMessage(err, 'Không thể lưu thông tin phòng'));
    }
  };

  return (
    <Dialog open={open} onClose={isSubmitting ? undefined : onClose} maxWidth="sm" fullWidth>
      <form onSubmit={handleSubmit}>
        <DialogTitle>
          <Stack direction="row" spacing={1.25} alignItems="center">
            <MeetingRoomRoundedIcon color="primary" />
            <span>{isEdit ? `Chỉnh sửa phòng ${room?.roomNumber}` : 'Thêm phòng trọ mới'}</span>
          </Stack>
        </DialogTitle>

        <DialogContent dividers>
          <Stack spacing={2} sx={{ mt: 0.5 }}>
            {errorMessage && <Alert severity="error">{errorMessage}</Alert>}

            <Grid container spacing={2}>
              <Grid size={{ xs: 12, sm: 6 }}>
                <TextField
                  label="Số phòng"
                  placeholder="VD: P.101"
                  value={form.roomNumber}
                  onChange={(e) => setForm((prev) => ({ ...prev, roomNumber: e.target.value }))}
                  required
                  fullWidth
                />
              </Grid>
              <Grid size={{ xs: 12, sm: 6 }}>
                <TextField
                  label="Tầng"
                  type="number"
                  slotProps={{ htmlInput: { min: 0, max: Math.max(totalFloors, 50) } }}
                  value={form.floor}
                  onChange={(e) => setForm((prev) => ({ ...prev, floor: Number(e.target.value) }))}
                  required
                  fullWidth
                  helperText={`Khu trọ có ${totalFloors} tầng`}
                />
              </Grid>

              <Grid size={{ xs: 12, sm: 4 }}>
                <TextField
                  label="Diện tích (m²)"
                  type="number"
                  slotProps={{ htmlInput: { min: 1, step: 0.5 } }}
                  value={form.areaSqm}
                  onChange={(e) => setForm((prev) => ({ ...prev, areaSqm: Number(e.target.value) }))}
                  required
                  fullWidth
                />
              </Grid>
              <Grid size={{ xs: 12, sm: 4 }}>
                <TextField
                  label="Số người tối đa"
                  type="number"
                  slotProps={{ htmlInput: { min: 1, max: 20 } }}
                  value={form.maxOccupants}
                  onChange={(e) =>
                    setForm((prev) => ({ ...prev, maxOccupants: Number(e.target.value) }))
                  }
                  required
                  fullWidth
                />
              </Grid>
              <Grid size={{ xs: 12, sm: 4 }}>
                <TextField
                  select
                  label="Trạng thái"
                  value={form.status ?? 'AVAILABLE'}
                  disabled={room?.status === 'OCCUPIED'}
                  onChange={(e) =>
                    setForm((prev) => ({ ...prev, status: e.target.value as RoomStatus }))
                  }
                  fullWidth
                >
                  {Object.entries(ROOM_STATUS_MAP).map(([key, meta]) => (
                    <MenuItem key={key} value={key}>
                      {meta.label}
                    </MenuItem>
                  ))}
                </TextField>
              </Grid>

              <Grid size={{ xs: 12, sm: 6 }}>
                <TextField
                  label="Giá thuê cơ bản (VNĐ/tháng)"
                  type="number"
                  slotProps={{ htmlInput: { min: 0, step: 100000 } }}
                  value={form.baseRent}
                  onChange={(e) => setForm((prev) => ({ ...prev, baseRent: Number(e.target.value) }))}
                  required
                  fullWidth
                />
              </Grid>
              <Grid size={{ xs: 12, sm: 6 }}>
                <TextField
                  label="Tiền cọc mặc định (VNĐ)"
                  type="number"
                  slotProps={{ htmlInput: { min: 0, step: 100000 } }}
                  value={form.defaultDeposit}
                  onChange={(e) =>
                    setForm((prev) => ({ ...prev, defaultDeposit: Number(e.target.value) }))
                  }
                  required
                  fullWidth
                />
              </Grid>

              <Grid size={{ xs: 12 }}>
                <Autocomplete
                  multiple
                  freeSolo
                  options={ROOM_AMENITY_SUGGESTIONS}
                  value={form.amenities ?? []}
                  onChange={(_event, newValue) =>
                    setForm((prev) => ({ ...prev, amenities: newValue }))
                  }
                  renderTags={(value, getTagProps) =>
                    value.map((option, index) => {
                      const { key, ...tagProps } = getTagProps({ index });
                      return <Chip key={key} label={option} size="small" {...tagProps} />;
                    })
                  }
                  renderInput={(params) => (
                    <TextField
                      {...params}
                      label="Tiện ích phòng"
                      placeholder="Chọn hoặc gõ tiện ích rồi nhấn Enter"
                    />
                  )}
                />
              </Grid>

              <Grid size={{ xs: 12 }}>
                <FormControlLabel
                  control={
                    <Switch
                      checked={Boolean(form.isListed)}
                      disabled={room?.status === 'OCCUPIED'}
                      onChange={(e) => setForm((prev) => ({ ...prev, isListed: e.target.checked }))}
                    />
                  }
                  label={
                    <Typography variant="body2">
                      Đăng tin công khai lên trang Tìm phòng (Marketplace)
                    </Typography>
                  }
                />
              </Grid>

              <Grid size={{ xs: 12 }}>
                <TextField
                  label="Tiêu đề đăng tin công khai"
                  placeholder="VD: Phòng ban công thoáng mát, đầy đủ nội thất gần ĐH Hutech"
                  value={form.listingTitle ?? ''}
                  onChange={(e) => setForm((prev) => ({ ...prev, listingTitle: e.target.value }))}
                  fullWidth
                />
              </Grid>

              <Grid size={{ xs: 12 }}>
                <TextField
                  label="Mô tả chi tiết phòng"
                  value={form.description ?? ''}
                  onChange={(e) => setForm((prev) => ({ ...prev, description: e.target.value }))}
                  multiline
                  minRows={2}
                  fullWidth
                />
              </Grid>
            </Grid>
          </Stack>
        </DialogContent>

        <DialogActions sx={{ px: 3, py: 2 }}>
          <Button onClick={onClose} disabled={isSubmitting}>
            Hủy
          </Button>
          <Button type="submit" variant="contained" disabled={isSubmitting}>
            {isSubmitting ? 'Đang lưu...' : isEdit ? 'Lưu thay đổi' : 'Tạo phòng'}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
