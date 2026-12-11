import AccountBalanceRoundedIcon from '@mui/icons-material/AccountBalanceRounded';
import ApartmentRoundedIcon from '@mui/icons-material/ApartmentRounded';
import {
  Alert,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Grid2 as Grid,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useEffect, useState, type FormEvent } from 'react';
import {
  useCreateBuildingMutation,
  useUpdateBuildingMutation,
} from '@/features/buildings/hooks/useBuildings';
import type { Building, BuildingPayload } from '@/features/buildings/types/building.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { VIETNAM_BANKS } from '@/shared/constants/statusMaps';

interface BuildingFormDialogProps {
  open: boolean;
  building: Building | null;
  onClose: () => void;
}

const DEFAULT_FORM: BuildingPayload = {
  name: '',
  code: '',
  address: '',
  ward: '',
  district: '',
  city: 'TP. Hồ Chí Minh',
  totalFloors: 3,
  description: '',
  bankCode: '',
  bankAccountNumber: '',
  bankAccountName: '',
  billingDay: 1,
  paymentDueDays: 5,
};

export function BuildingFormDialog({ open, building, onClose }: BuildingFormDialogProps) {
  const [form, setForm] = useState<BuildingPayload>(DEFAULT_FORM);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const createMutation = useCreateBuildingMutation();
  const updateMutation = useUpdateBuildingMutation();
  const isEdit = Boolean(building);
  const isSubmitting = createMutation.isPending || updateMutation.isPending;

  useEffect(() => {
    if (!open) return;
    setErrorMessage(null);
    if (building) {
      setForm({
        name: building.name,
        code: building.code,
        address: building.address,
        ward: building.ward ?? '',
        district: building.district,
        city: building.city,
        totalFloors: building.totalFloors,
        description: building.description ?? '',
        bankCode: building.bankCode ?? '',
        bankAccountNumber: building.bankAccountNumber ?? '',
        bankAccountName: building.bankAccountName ?? '',
        billingDay: building.billingDay,
        paymentDueDays: building.paymentDueDays,
      });
    } else {
      setForm(DEFAULT_FORM);
    }
  }, [building, open]);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setErrorMessage(null);

    const payload: BuildingPayload = {
      ...form,
      totalFloors: Number(form.totalFloors) || 1,
      billingDay: Number(form.billingDay) || 1,
      paymentDueDays: Number(form.paymentDueDays) || 5,
    };

    try {
      if (building) {
        await updateMutation.mutateAsync({ buildingId: building.id, payload });
      } else {
        await createMutation.mutateAsync(payload);
      }
      onClose();
    } catch (err) {
      setErrorMessage(extractApiErrorMessage(err, 'Không thể lưu thông tin khu trọ'));
    }
  };

  return (
    <Dialog open={open} onClose={isSubmitting ? undefined : onClose} maxWidth="md" fullWidth>
      <form onSubmit={handleSubmit}>
        <DialogTitle>
          <Stack direction="row" spacing={1.25} alignItems="center">
            <ApartmentRoundedIcon color="primary" />
            <span>{isEdit ? `Chỉnh sửa khu trọ ${building?.name}` : 'Thêm khu trọ / tòa nhà mới'}</span>
          </Stack>
        </DialogTitle>

        <DialogContent dividers>
          <Stack spacing={2.5} sx={{ mt: 0.5 }}>
            {errorMessage && <Alert severity="error">{errorMessage}</Alert>}

            <Grid container spacing={2}>
              <Grid size={{ xs: 12, sm: 8 }}>
                <TextField
                  label="Tên khu trọ / Tòa nhà"
                  placeholder="VD: Nhà trọ Xanh Bình Thạnh"
                  value={form.name}
                  onChange={(e) => setForm((prev) => ({ ...prev, name: e.target.value }))}
                  required
                  fullWidth
                />
              </Grid>
              <Grid size={{ xs: 12, sm: 4 }}>
                <TextField
                  label="Mã khu trọ"
                  placeholder="VD: BT-01"
                  value={form.code}
                  onChange={(e) => setForm((prev) => ({ ...prev, code: e.target.value.toUpperCase() }))}
                  required
                  fullWidth
                  helperText="Mã duy nhất trong tài khoản"
                />
              </Grid>

              <Grid size={{ xs: 12 }}>
                <TextField
                  label="Địa chỉ chi tiết"
                  placeholder="Số nhà, tên đường..."
                  value={form.address}
                  onChange={(e) => setForm((prev) => ({ ...prev, address: e.target.value }))}
                  required
                  fullWidth
                />
              </Grid>

              <Grid size={{ xs: 12, sm: 4 }}>
                <TextField
                  label="Phường / Xã"
                  value={form.ward ?? ''}
                  onChange={(e) => setForm((prev) => ({ ...prev, ward: e.target.value }))}
                  fullWidth
                />
              </Grid>
              <Grid size={{ xs: 12, sm: 4 }}>
                <TextField
                  label="Quận / Huyện"
                  value={form.district}
                  onChange={(e) => setForm((prev) => ({ ...prev, district: e.target.value }))}
                  required
                  fullWidth
                />
              </Grid>
              <Grid size={{ xs: 12, sm: 4 }}>
                <TextField
                  label="Tỉnh / Thành phố"
                  value={form.city}
                  onChange={(e) => setForm((prev) => ({ ...prev, city: e.target.value }))}
                  required
                  fullWidth
                />
              </Grid>

              <Grid size={{ xs: 12, sm: 4 }}>
                <TextField
                  label="Số tầng"
                  type="number"
                  slotProps={{ htmlInput: { min: 1, max: 100 } }}
                  value={form.totalFloors}
                  onChange={(e) => setForm((prev) => ({ ...prev, totalFloors: Number(e.target.value) }))}
                  required
                  fullWidth
                />
              </Grid>
              <Grid size={{ xs: 12, sm: 4 }}>
                <TextField
                  label="Ngày chốt hóa đơn hàng tháng"
                  type="number"
                  slotProps={{ htmlInput: { min: 1, max: 28 } }}
                  value={form.billingDay}
                  onChange={(e) => setForm((prev) => ({ ...prev, billingDay: Number(e.target.value) }))}
                  required
                  fullWidth
                  helperText="Từ ngày 1 đến 28"
                />
              </Grid>
              <Grid size={{ xs: 12, sm: 4 }}>
                <TextField
                  label="Hạn thanh toán (ngày)"
                  type="number"
                  slotProps={{ htmlInput: { min: 1, max: 30 } }}
                  value={form.paymentDueDays}
                  onChange={(e) => setForm((prev) => ({ ...prev, paymentDueDays: Number(e.target.value) }))}
                  required
                  fullWidth
                  helperText="Số ngày sau ngày phát hành"
                />
              </Grid>

              <Grid size={{ xs: 12 }}>
                <TextField
                  label="Mô tả khu trọ"
                  placeholder="Gần trường đại học, giờ giấc tự do, camera an ninh 24/7..."
                  value={form.description ?? ''}
                  onChange={(e) => setForm((prev) => ({ ...prev, description: e.target.value }))}
                  multiline
                  minRows={2}
                  fullWidth
                />
              </Grid>
            </Grid>

            <Divider />

            <Stack spacing={1.5}>
              <Stack direction="row" spacing={1} alignItems="center">
                <AccountBalanceRoundedIcon fontSize="small" color="primary" />
                <Typography variant="subtitle2" fontWeight={700}>
                  Tài khoản ngân hàng nhận tiền (tạo mã VietQR trên hóa đơn)
                </Typography>
              </Stack>

              <Grid container spacing={2}>
                <Grid size={{ xs: 12, sm: 4 }}>
                  <TextField
                    select
                    label="Ngân hàng"
                    value={form.bankCode ?? ''}
                    onChange={(e) => setForm((prev) => ({ ...prev, bankCode: e.target.value }))}
                    fullWidth
                  >
                    <MenuItem value="">— Chưa cấu hình —</MenuItem>
                    {VIETNAM_BANKS.map((bank) => (
                      <MenuItem key={bank.code} value={bank.code}>
                        {bank.name}
                      </MenuItem>
                    ))}
                  </TextField>
                </Grid>
                <Grid size={{ xs: 12, sm: 4 }}>
                  <TextField
                    label="Số tài khoản"
                    placeholder="VD: 0123456789"
                    value={form.bankAccountNumber ?? ''}
                    onChange={(e) => setForm((prev) => ({ ...prev, bankAccountNumber: e.target.value }))}
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12, sm: 4 }}>
                  <TextField
                    label="Tên chủ tài khoản (không dấu)"
                    placeholder="VD: NGUYEN VAN A"
                    value={form.bankAccountName ?? ''}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, bankAccountName: e.target.value.toUpperCase() }))
                    }
                    fullWidth
                  />
                </Grid>
              </Grid>
            </Stack>
          </Stack>
        </DialogContent>

        <DialogActions sx={{ px: 3, py: 2 }}>
          <Button onClick={onClose} disabled={isSubmitting}>
            Hủy
          </Button>
          <Button type="submit" variant="contained" disabled={isSubmitting}>
            {isSubmitting ? 'Đang lưu...' : isEdit ? 'Lưu thay đổi' : 'Tạo khu trọ'}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
