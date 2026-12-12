import AddRoundedIcon from '@mui/icons-material/AddRounded';
import BoltRoundedIcon from '@mui/icons-material/BoltRounded';
import DeleteOutlineRoundedIcon from '@mui/icons-material/DeleteOutlineRounded';
import EditRoundedIcon from '@mui/icons-material/EditRounded';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  FormControlLabel,
  Grid2 as Grid,
  IconButton,
  MenuItem,
  Stack,
  Switch,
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
import { useState, type FormEvent } from 'react';
import {
  useBuildingServicesQuery,
  useCreateServiceConfigMutation,
  useDeleteServiceConfigMutation,
  useUpdateServiceConfigMutation,
} from '@/features/buildings/hooks/useBuildings';
import type {
  Building,
  PricingModel,
  ServiceConfig,
  ServiceConfigPayload,
  ServiceType,
  TierRule,
} from '@/features/buildings/types/building.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import {
  PRICING_MODEL_DEFAULT_UNITS,
  PRICING_MODEL_LABELS,
  SERVICE_TYPE_LABELS,
} from '@/shared/constants/statusMaps';
import { formatVnd } from '@/shared/utils/format';

interface ServiceConfigDialogProps {
  building: Building | null;
  onClose: () => void;
}

const DEFAULT_TIER_RULES: TierRule[] = [
  { fromUsage: 0, toUsage: 50, unitPrice: 1806 },
  { fromUsage: 50, toUsage: 100, unitPrice: 1866 },
  { fromUsage: 100, toUsage: null, unitPrice: 2167 },
];

const INITIAL_FORM: ServiceConfigPayload = {
  serviceType: 'ELECTRICITY',
  name: 'Tiền điện sinh hoạt',
  pricingModel: 'METER',
  unitPrice: 3800,
  unitLabel: 'kWh',
  tierRules: null,
  isMandatory: true,
  isActive: true,
};

export function ServiceConfigDialog({ building, onClose }: ServiceConfigDialogProps) {
  const [editingService, setEditingService] = useState<ServiceConfig | null>(null);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState<ServiceConfigPayload>(INITIAL_FORM);
  const [tierRules, setTierRules] = useState<TierRule[]>(DEFAULT_TIER_RULES);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const buildingId = building?.id ?? '';
  const { data: services = [], isLoading } = useBuildingServicesQuery(building?.id ?? null);
  const createMutation = useCreateServiceConfigMutation(buildingId);
  const updateMutation = useUpdateServiceConfigMutation(buildingId);
  const deleteMutation = useDeleteServiceConfigMutation(buildingId);

  const isSaving = createMutation.isPending || updateMutation.isPending;

  const openCreateForm = () => {
    setEditingService(null);
    setForm(INITIAL_FORM);
    setTierRules(DEFAULT_TIER_RULES);
    setErrorMessage(null);
    setShowForm(true);
  };

  const openEditForm = (service: ServiceConfig) => {
    setEditingService(service);
    setForm({
      serviceType: service.serviceType,
      name: service.name,
      pricingModel: service.pricingModel,
      unitPrice: service.unitPrice,
      unitLabel: service.unitLabel,
      tierRules: service.tierRules,
      isMandatory: service.isMandatory,
      isActive: service.isActive,
    });
    setTierRules(service.tierRules && service.tierRules.length > 0 ? service.tierRules : DEFAULT_TIER_RULES);
    setErrorMessage(null);
    setShowForm(true);
  };

  const handlePricingModelChange = (nextModel: PricingModel) => {
    setForm((prev) => ({
      ...prev,
      pricingModel: nextModel,
      unitLabel: prev.unitLabel || PRICING_MODEL_DEFAULT_UNITS[nextModel] || 'đơn vị',
      unitPrice: nextModel === 'TIERED' ? 0 : prev.unitPrice,
    }));
  };

  const handleAddTier = () => {
    setTierRules((prev) => {
      const last = prev[prev.length - 1];
      const nextFrom = last?.toUsage ?? (last ? last.fromUsage + 50 : 0);
      const updated = prev.map((tier, idx) =>
        idx === prev.length - 1 && tier.toUsage === null
          ? { ...tier, toUsage: nextFrom }
          : tier,
      );
      return [...updated, { fromUsage: nextFrom, toUsage: null, unitPrice: last?.unitPrice ?? 2500 }];
    });
  };

  const handleUpdateTier = (index: number, field: keyof TierRule, rawValue: string) => {
    setTierRules((prev) =>
      prev.map((tier, idx) => {
        if (idx !== index) return tier;
        if (field === 'toUsage' && rawValue.trim() === '') {
          return { ...tier, toUsage: null };
        }
        return { ...tier, [field]: Number(rawValue) || 0 };
      }),
    );
  };

  const handleRemoveTier = (index: number) => {
    setTierRules((prev) => prev.filter((_, idx) => idx !== index));
  };

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    if (!building) return;
    setErrorMessage(null);

    const payload: ServiceConfigPayload = {
      ...form,
      unitPrice: form.pricingModel === 'TIERED' ? 0 : Number(form.unitPrice) || 0,
      tierRules: form.pricingModel === 'TIERED' ? tierRules : null,
    };

    try {
      if (editingService) {
        await updateMutation.mutateAsync({ serviceId: editingService.id, payload });
      } else {
        await createMutation.mutateAsync(payload);
      }
      setShowForm(false);
      setEditingService(null);
    } catch (err) {
      setErrorMessage(extractApiErrorMessage(err, 'Không thể lưu cấu hình dịch vụ'));
    }
  };

  const handleDelete = async (serviceId: string) => {
    setErrorMessage(null);
    try {
      await deleteMutation.mutateAsync(serviceId);
    } catch (err) {
      setErrorMessage(extractApiErrorMessage(err, 'Không thể xóa cấu hình dịch vụ'));
    }
  };

  return (
    <Dialog open={Boolean(building)} onClose={onClose} maxWidth="md" fullWidth>
      <DialogTitle>
        <Stack direction="row" justifyContent="space-between" alignItems="center" spacing={2}>
          <Stack direction="row" spacing={1.25} alignItems="center">
            <BoltRoundedIcon color="primary" />
            <Box>
              <Typography variant="h6" fontWeight={700} lineHeight={1.2}>
                Bảng giá dịch vụ khu trọ
              </Typography>
              <Typography variant="caption" color="text.secondary">
                {building?.name} ({building?.code}) — Hỗ trợ bậc thang, công tơ, đầu người, cố định
              </Typography>
            </Box>
          </Stack>
          {!showForm && (
            <Button variant="contained" size="small" startIcon={<AddRoundedIcon />} onClick={openCreateForm}>
              Thêm dịch vụ
            </Button>
          )}
        </Stack>
      </DialogTitle>

      <DialogContent dividers>
        <Stack spacing={2.5}>
          {errorMessage && <Alert severity="error">{errorMessage}</Alert>}

          {showForm && (
            <Box
              component="form"
              onSubmit={handleSubmit}
              className="p-4 rounded-xl bg-slate-50 border border-slate-200"
            >
              <Typography variant="subtitle2" fontWeight={700} sx={{ mb: 2 }}>
                {editingService ? `Cập nhật dịch vụ: ${editingService.name}` : 'Thêm dịch vụ mới'}
              </Typography>

              <Grid container spacing={2}>
                <Grid size={{ xs: 12, sm: 4 }}>
                  <TextField
                    select
                    label="Loại dịch vụ"
                    size="small"
                    value={form.serviceType}
                    onChange={(e) => {
                      const nextType = e.target.value as ServiceType;
                      setForm((prev) => ({
                        ...prev,
                        serviceType: nextType,
                        name: prev.name || SERVICE_TYPE_LABELS[nextType],
                      }));
                    }}
                    fullWidth
                  >
                    {Object.entries(SERVICE_TYPE_LABELS).map(([key, label]) => (
                      <MenuItem key={key} value={key}>
                        {label}
                      </MenuItem>
                    ))}
                  </TextField>
                </Grid>

                <Grid size={{ xs: 12, sm: 8 }}>
                  <TextField
                    label="Tên hiển thị trên hóa đơn"
                    size="small"
                    value={form.name}
                    onChange={(e) => setForm((prev) => ({ ...prev, name: e.target.value }))}
                    required
                    fullWidth
                  />
                </Grid>

                <Grid size={{ xs: 12, sm: 5 }}>
                  <TextField
                    select
                    label="Phương thức tính phí"
                    size="small"
                    value={form.pricingModel}
                    onChange={(e) => handlePricingModelChange(e.target.value as PricingModel)}
                    fullWidth
                  >
                    {Object.entries(PRICING_MODEL_LABELS).map(([key, label]) => (
                      <MenuItem key={key} value={key}>
                        {label}
                      </MenuItem>
                    ))}
                  </TextField>
                </Grid>

                {form.pricingModel !== 'TIERED' && (
                  <Grid size={{ xs: 12, sm: 4 }}>
                    <TextField
                      label="Đơn giá (VNĐ)"
                      type="number"
                      size="small"
                      slotProps={{ htmlInput: { min: 0, step: 'any' } }}
                      value={form.unitPrice}
                      onChange={(e) => setForm((prev) => ({ ...prev, unitPrice: Number(e.target.value) }))}
                      required
                      fullWidth
                    />
                  </Grid>
                )}

                <Grid size={{ xs: 12, sm: form.pricingModel === 'TIERED' ? 7 : 3 }}>
                  <TextField
                    label="Đơn vị tính"
                    size="small"
                    placeholder="kWh, m³, người, phòng..."
                    value={form.unitLabel}
                    onChange={(e) => setForm((prev) => ({ ...prev, unitLabel: e.target.value }))}
                    required
                    fullWidth
                  />
                </Grid>
              </Grid>

              {form.pricingModel === 'TIERED' && (
                <Box className="mt-4 p-3 rounded-lg bg-white border border-slate-200">
                  <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 1.5 }}>
                    <Typography variant="body2" fontWeight={700}>
                      Cấu hình bậc thang lũy tiến (để trống &quot;Đến mức&quot; ở bậc cuối = không giới hạn)
                    </Typography>
                    <Button size="small" startIcon={<AddRoundedIcon />} onClick={handleAddTier}>
                      Thêm bậc
                    </Button>
                  </Stack>

                  <Stack spacing={1.25}>
                    {tierRules.map((tier, index) => (
                      <Grid container spacing={1.5} alignItems="center" key={index}>
                        <Grid size={{ xs: 12, sm: 3.5 }}>
                          <TextField
                            label={`Bậc ${index + 1} — Từ`}
                            type="number"
                            size="small"
                            slotProps={{ htmlInput: { min: 0, step: 1 } }}
                            value={tier.fromUsage}
                            onChange={(e) => handleUpdateTier(index, 'fromUsage', e.target.value)}
                            required
                            fullWidth
                          />
                        </Grid>
                        <Grid size={{ xs: 12, sm: 3.5 }}>
                          <TextField
                            label="Đến mức"
                            type="number"
                            size="small"
                            placeholder="Không giới hạn"
                            slotProps={{ htmlInput: { min: 0, step: 1 } }}
                            value={tier.toUsage ?? ''}
                            onChange={(e) => handleUpdateTier(index, 'toUsage', e.target.value)}
                            fullWidth
                          />
                        </Grid>
                        <Grid size={{ xs: 10, sm: 4 }}>
                          <TextField
                            label="Đơn giá (VNĐ)"
                            type="number"
                            size="small"
                            slotProps={{ htmlInput: { min: 0, step: 'any' } }}
                            value={tier.unitPrice}
                            onChange={(e) => handleUpdateTier(index, 'unitPrice', e.target.value)}
                            required
                            fullWidth
                          />
                        </Grid>
                        <Grid size={{ xs: 2, sm: 1 }} textAlign="right">
                          <IconButton
                            size="small"
                            color="error"
                            disabled={tierRules.length <= 1}
                            onClick={() => handleRemoveTier(index)}
                          >
                            <DeleteOutlineRoundedIcon fontSize="small" />
                          </IconButton>
                        </Grid>
                      </Grid>
                    ))}
                  </Stack>
                </Box>
              )}

              <Stack direction="row" spacing={3} sx={{ mt: 2 }}>
                <FormControlLabel
                  control={
                    <Switch
                      size="small"
                      checked={Boolean(form.isMandatory)}
                      onChange={(e) => setForm((prev) => ({ ...prev, isMandatory: e.target.checked }))}
                    />
                  }
                  label={<Typography variant="body2">Bắt buộc áp dụng mọi phòng</Typography>}
                />
                <FormControlLabel
                  control={
                    <Switch
                      size="small"
                      checked={Boolean(form.isActive)}
                      onChange={(e) => setForm((prev) => ({ ...prev, isActive: e.target.checked }))}
                    />
                  }
                  label={<Typography variant="body2">Đang áp dụng</Typography>}
                />
              </Stack>

              <Divider sx={{ my: 2 }} />

              <Stack direction="row" spacing={1.5} justifyContent="flex-end">
                <Button
                  size="small"
                  onClick={() => {
                    setShowForm(false);
                    setEditingService(null);
                  }}
                >
                  Hủy
                </Button>
                <Button type="submit" variant="contained" size="small" disabled={isSaving}>
                  {isSaving ? 'Đang lưu...' : editingService ? 'Cập nhật dịch vụ' : 'Lưu dịch vụ'}
                </Button>
              </Stack>
            </Box>
          )}

          {isLoading ? (
            <Box className="py-8 flex justify-center">
              <CircularProgress size={26} />
            </Box>
          ) : services.length === 0 ? (
            <Box className="py-8 text-center">
              <Typography variant="body2" color="text.secondary" gutterBottom>
                Khu trọ này chưa có cấu hình bảng giá dịch vụ nào.
              </Typography>
              {!showForm && (
                <Button variant="outlined" size="small" startIcon={<AddRoundedIcon />} onClick={openCreateForm}>
                  Tạo dịch vụ đầu tiên (Điện, Nước, Internet...)
                </Button>
              )}
            </Box>
          ) : (
            <TableContainer className="border border-slate-200 rounded-xl">
              <Table size="small">
                <TableHead sx={{ bgcolor: 'grey.50' }}>
                  <TableRow>
                    <TableCell>Dịch vụ</TableCell>
                    <TableCell>Cách tính</TableCell>
                    <TableCell>Đơn giá</TableCell>
                    <TableCell>Trạng thái</TableCell>
                    <TableCell align="right">Thao tác</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {services.map((svc) => (
                    <TableRow key={svc.id} hover>
                      <TableCell>
                        <Typography variant="body2" fontWeight={600}>
                          {svc.name}
                        </Typography>
                        <Typography variant="caption" color="text.secondary">
                          {SERVICE_TYPE_LABELS[svc.serviceType] ?? svc.serviceType}
                          {svc.isMandatory ? ' • Bắt buộc' : ' • Tùy chọn'}
                        </Typography>
                      </TableCell>
                      <TableCell>
                        <Chip
                          size="small"
                          label={PRICING_MODEL_LABELS[svc.pricingModel] ?? svc.pricingModel}
                          variant="outlined"
                        />
                      </TableCell>
                      <TableCell>
                        {svc.pricingModel === 'TIERED' && svc.tierRules ? (
                          <Stack spacing={0.25}>
                            {svc.tierRules.map((t, idx) => (
                              <Typography key={idx} variant="caption" color="text.secondary">
                                {t.fromUsage} – {t.toUsage ?? '∞'} {svc.unitLabel}:{' '}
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
                      <TableCell>
                        <Chip
                          size="small"
                          label={svc.isActive ? 'Đang dùng' : 'Tạm ngưng'}
                          color={svc.isActive ? 'success' : 'default'}
                        />
                      </TableCell>
                      <TableCell align="right">
                        <Tooltip title="Sửa dịch vụ">
                          <IconButton size="small" onClick={() => openEditForm(svc)}>
                            <EditRoundedIcon fontSize="small" />
                          </IconButton>
                        </Tooltip>
                        <Tooltip title="Xóa dịch vụ">
                          <IconButton
                            size="small"
                            color="error"
                            disabled={deleteMutation.isPending}
                            onClick={() => handleDelete(svc.id)}
                          >
                            <DeleteOutlineRoundedIcon fontSize="small" />
                          </IconButton>
                        </Tooltip>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </Stack>
      </DialogContent>

      <DialogActions sx={{ px: 3, py: 1.5 }}>
        <Button onClick={onClose}>Đóng</Button>
      </DialogActions>
    </Dialog>
  );
}
