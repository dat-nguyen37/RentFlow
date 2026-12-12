import AddRoundedIcon from '@mui/icons-material/AddRounded';
import BuildRoundedIcon from '@mui/icons-material/BuildRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Collapse,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useState, type FormEvent } from 'react';
import {
  useCreateTenantMaintenanceMutation,
  useTenantMaintenanceQuery,
} from '@/features/maintenance/hooks/useMaintenance';
import type {
  MaintenanceCategory,
  MaintenancePriority,
} from '@/features/maintenance/types/maintenance.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import {
  MAINTENANCE_CATEGORY_LABELS,
  MAINTENANCE_PRIORITY_MAP,
  MAINTENANCE_STATUS_MAP,
} from '@/shared/constants/statusMaps';
import { formatDateTime } from '@/shared/utils/format';

export function TenantMaintenancePage() {
  const { data: tickets = [], isLoading, error } = useTenantMaintenanceQuery();
  const createMutation = useCreateTenantMaintenanceMutation();

  const [showForm, setShowForm] = useState(false);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState<MaintenanceCategory>('ELECTRICAL');
  const [priority, setPriority] = useState<MaintenancePriority>('MEDIUM');
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setFeedback(null);
    try {
      await createMutation.mutateAsync({
        title: title.trim(),
        description: description.trim(),
        category,
        priority,
      });
      setTitle('');
      setDescription('');
      setShowForm(false);
      setFeedback({ type: 'success', text: 'Đã gửi yêu cầu sửa chữa tới Chủ trọ thành công!' });
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể gửi yêu cầu sửa chữa') });
    }
  };

  return (
    <Stack spacing={2.5}>
      <Stack direction="row" justifyContent="space-between" alignItems="center">
        <Box>
          <Typography variant="h6" fontWeight={700}>
            Yêu cầu sửa chữa
          </Typography>
          <Typography variant="caption" color="text.secondary">
            Báo sự cố điện, nước, thiết bị và theo dõi tiến độ xử lý
          </Typography>
        </Box>
        <Button
          size="small"
          variant="contained"
          startIcon={<AddRoundedIcon />}
          onClick={() => setShowForm((v) => !v)}
        >
          {showForm ? 'Đóng' : 'Báo sự cố'}
        </Button>
      </Stack>

      {feedback && (
        <Alert severity={feedback.type} onClose={() => setFeedback(null)}>
          {feedback.text}
        </Alert>
      )}
      {error && (
        <Alert severity="error">
          {extractApiErrorMessage(error, 'Không thể tải danh sách yêu cầu sửa chữa')}
        </Alert>
      )}

      <Collapse in={showForm}>
        <Card variant="outlined" sx={{ borderRadius: 3 }}>
          <CardContent>
            <Box component="form" onSubmit={handleSubmit}>
              <Stack spacing={1.75}>
                <Typography variant="subtitle2" fontWeight={700}>
                  Gửi yêu cầu sửa chữa mới
                </Typography>
                <TextField
                  label="Tiêu đề sự cố"
                  placeholder="VD: Máy lạnh không mát / Vòi nước rò rỉ"
                  size="small"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  required
                  fullWidth
                />
                <Stack direction="row" spacing={1.5}>
                  <TextField
                    select
                    label="Danh mục"
                    size="small"
                    value={category}
                    onChange={(e) => setCategory(e.target.value as MaintenanceCategory)}
                    fullWidth
                  >
                    {Object.entries(MAINTENANCE_CATEGORY_LABELS).map(([k, label]) => (
                      <MenuItem key={k} value={k}>
                        {label}
                      </MenuItem>
                    ))}
                  </TextField>
                  <TextField
                    select
                    label="Mức độ"
                    size="small"
                    value={priority}
                    onChange={(e) => setPriority(e.target.value as MaintenancePriority)}
                    fullWidth
                  >
                    {Object.entries(MAINTENANCE_PRIORITY_MAP).map(([k, meta]) => (
                      <MenuItem key={k} value={k}>
                        {meta.label}
                      </MenuItem>
                    ))}
                  </TextField>
                </Stack>
                <TextField
                  label="Mô tả chi tiết tình trạng"
                  size="small"
                  multiline
                  minRows={3}
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  required
                  fullWidth
                />
                <Button type="submit" variant="contained" disabled={createMutation.isPending}>
                  {createMutation.isPending ? 'Đang gửi...' : 'Gửi yêu cầu ngay'}
                </Button>
              </Stack>
            </Box>
          </CardContent>
        </Card>
      </Collapse>

      {isLoading ? (
        <Box className="py-10 flex justify-center">
          <CircularProgress />
        </Box>
      ) : tickets.length === 0 ? (
        <Card variant="outlined" sx={{ borderRadius: 3, p: 4, textAlign: 'center' }}>
          <BuildRoundedIcon sx={{ fontSize: 40, color: 'text.disabled', mb: 1 }} />
          <Typography variant="subtitle2" fontWeight={700}>
            Bạn chưa gửi yêu cầu sửa chữa nào
          </Typography>
        </Card>
      ) : (
        <Stack spacing={1.5}>
          {tickets.map((t) => {
            const statusMeta = MAINTENANCE_STATUS_MAP[t.status];
            const prioMeta = MAINTENANCE_PRIORITY_MAP[t.priority];
            return (
              <Card key={t.id} variant="outlined" sx={{ borderRadius: 3 }}>
                <CardContent>
                  <Stack direction="row" justifyContent="space-between" alignItems="flex-start" spacing={1}>
                    <Typography variant="subtitle2" fontWeight={700}>
                      {t.title}
                    </Typography>
                    <Chip
                      size="small"
                      label={statusMeta?.label ?? t.status}
                      color={statusMeta?.color ?? 'default'}
                    />
                  </Stack>
                  <Typography variant="caption" color="text.secondary" display="block" sx={{ mt: 0.5 }}>
                    {MAINTENANCE_CATEGORY_LABELS[t.category] ?? t.category} • Ưu tiên:{' '}
                    <strong>{prioMeta?.label ?? t.priority}</strong> • {formatDateTime(t.createdAt)}
                  </Typography>
                  <Typography variant="body2" sx={{ mt: 1 }}>
                    {t.description}
                  </Typography>
                  {t.resolutionNotes && (
                    <Alert severity="info" sx={{ mt: 1.5, py: 0.5 }}>
                      <strong>Phản hồi Chủ trọ:</strong> {t.resolutionNotes}
                    </Alert>
                  )}
                </CardContent>
              </Card>
            );
          })}
        </Stack>
      )}
    </Stack>
  );
}
