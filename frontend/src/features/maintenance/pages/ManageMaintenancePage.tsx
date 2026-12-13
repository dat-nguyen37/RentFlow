import BuildRoundedIcon from '@mui/icons-material/BuildRounded';
import EditRoundedIcon from '@mui/icons-material/EditRounded';
import {
  Alert,
  Box,
  Button,
  Card,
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
  Typography,
} from '@mui/material';
import { useState, type FormEvent } from 'react';
import { useBuildingsQuery } from '@/features/buildings/hooks/useBuildings';
import {
  useManageMaintenanceQuery,
  useUpdateMaintenanceMutation,
} from '@/features/maintenance/hooks/useMaintenance';
import type {
  MaintenancePriority,
  MaintenanceStatus,
  MaintenanceTicket,
} from '@/features/maintenance/types/maintenance.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { AppTablePagination } from '@/shared/components/AppTablePagination';
import {
  MAINTENANCE_CATEGORY_LABELS,
  MAINTENANCE_PRIORITY_MAP,
  MAINTENANCE_STATUS_MAP,
} from '@/shared/constants/statusMaps';
import { useTablePagination } from '@/shared/hooks/useTablePagination';
import { formatDateTime, formatVnd } from '@/shared/utils/format';

export function ManageMaintenancePage() {
  const [buildingId, setBuildingId] = useState('');
  const [statusFilter, setStatusFilter] = useState<MaintenanceStatus | ''>('');
  const [priorityFilter, setPriorityFilter] = useState<MaintenancePriority | ''>('');

  const [editingTicket, setEditingTicket] = useState<MaintenanceTicket | null>(null);
  const [nextStatus, setNextStatus] = useState<MaintenanceStatus>('IN_PROGRESS');
  const [nextPriority, setNextPriority] = useState<MaintenancePriority>('MEDIUM');
  const [resolutionNotes, setResolutionNotes] = useState('');
  const [estimatedCost, setEstimatedCost] = useState(0);
  const [actualCost, setActualCost] = useState(0);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const { data: buildings = [] } = useBuildingsQuery();
  const { data: tickets = [], isLoading, error } = useManageMaintenanceQuery({
    buildingId: buildingId || undefined,
    status: statusFilter || undefined,
    priority: priorityFilter || undefined,
  });
  const updateMutation = useUpdateMaintenanceMutation();
  const pagination = useTablePagination(tickets, 10);

  const openEdit = (ticket: MaintenanceTicket) => {
    setEditingTicket(ticket);
    setNextStatus(ticket.status);
    setNextPriority(ticket.priority);
    setResolutionNotes(ticket.resolutionNotes ?? '');
    setEstimatedCost(ticket.estimatedCost);
    setActualCost(ticket.actualCost);
    setErrorMessage(null);
  };

  const handleSave = async (event: FormEvent) => {
    event.preventDefault();
    if (!editingTicket) return;
    setErrorMessage(null);
    try {
      await updateMutation.mutateAsync({
        ticketId: editingTicket.id,
        payload: {
          status: nextStatus,
          priority: nextPriority,
          resolutionNotes: resolutionNotes.trim() || undefined,
          estimatedCost: Number(estimatedCost) || 0,
          actualCost: Number(actualCost) || 0,
        },
      });
      setEditingTicket(null);
    } catch (err) {
      setErrorMessage(extractApiErrorMessage(err, 'Không thể cập nhật yêu cầu sửa chữa'));
    }
  };

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h5" fontWeight={700}>
          Yêu cầu Sửa chữa &amp; Bảo trì
        </Typography>
        <Typography variant="body2" color="text.secondary">
          Tiếp nhận sự cố từ Khách thuê, cập nhật tiến độ xử lý và ghi nhận chi phí sửa chữa.
        </Typography>
      </Box>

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
                  {b.name}
                </MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid size={{ xs: 12, sm: 4 }}>
            <TextField
              select
              size="small"
              label="Trạng thái"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value as MaintenanceStatus | '')}
              fullWidth
            >
              <MenuItem value="">Tất cả trạng thái</MenuItem>
              {Object.entries(MAINTENANCE_STATUS_MAP).map(([k, meta]) => (
                <MenuItem key={k} value={k}>
                  {meta.label}
                </MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid size={{ xs: 12, sm: 4 }}>
            <TextField
              select
              size="small"
              label="Mức độ ưu tiên"
              value={priorityFilter}
              onChange={(e) => setPriorityFilter(e.target.value as MaintenancePriority | '')}
              fullWidth
            >
              <MenuItem value="">Tất cả mức độ</MenuItem>
              {Object.entries(MAINTENANCE_PRIORITY_MAP).map(([k, meta]) => (
                <MenuItem key={k} value={k}>
                  {meta.label}
                </MenuItem>
              ))}
            </TextField>
          </Grid>
        </Grid>
      </Card>

      {error && (
        <Alert severity="error">
          {extractApiErrorMessage(error, 'Không thể tải danh sách sự cố')}
        </Alert>
      )}

      {isLoading ? (
        <Box className="py-12 flex justify-center">
          <CircularProgress />
        </Box>
      ) : tickets.length === 0 ? (
        <Card variant="outlined" sx={{ borderRadius: 3, p: 5, textAlign: 'center' }}>
          <BuildRoundedIcon sx={{ fontSize: 48, color: 'text.disabled', mb: 1 }} />
          <Typography variant="h6" fontWeight={700}>
            Chưa có yêu cầu sửa chữa nào
          </Typography>
        </Card>
      ) : (
        <TableContainer component={Card} variant="outlined" sx={{ borderRadius: 3 }}>
          <Table size="small">
            <TableHead sx={{ bgcolor: 'grey.50' }}>
              <TableRow>
                <TableCell>Sự cố &amp; Phòng</TableCell>
                <TableCell>Người báo</TableCell>
                <TableCell>Ưu tiên</TableCell>
                <TableCell>Trạng thái</TableCell>
                <TableCell align="right">Chi phí thực tế</TableCell>
                <TableCell align="right">Thao tác</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {pagination.paginatedItems.map((t) => {
                const statusMeta = MAINTENANCE_STATUS_MAP[t.status];
                const prioMeta = MAINTENANCE_PRIORITY_MAP[t.priority];
                return (
                  <TableRow key={t.id} hover>
                    <TableCell>
                      <Typography variant="body2" fontWeight={700}>
                        {t.title}
                      </Typography>
                      <Typography variant="caption" color="text.secondary" display="block">
                        {t.buildingName} • Phòng {t.roomNumber} •{' '}
                        {MAINTENANCE_CATEGORY_LABELS[t.category] ?? t.category}
                      </Typography>
                      <Typography variant="caption" color="text.secondary">
                        {t.description}
                      </Typography>
                    </TableCell>
                    <TableCell>
                      <Typography variant="body2">{t.reportedByName}</Typography>
                      <Typography variant="caption" color="text.secondary">
                        {t.reportedByPhone} • {formatDateTime(t.createdAt)}
                      </Typography>
                    </TableCell>
                    <TableCell>
                      <Chip
                        size="small"
                        variant="outlined"
                        label={prioMeta?.label ?? t.priority}
                        color={prioMeta?.color ?? 'default'}
                      />
                    </TableCell>
                    <TableCell>
                      <Chip
                        size="small"
                        label={statusMeta?.label ?? t.status}
                        color={statusMeta?.color ?? 'default'}
                      />
                    </TableCell>
                    <TableCell align="right">{formatVnd(t.actualCost)}</TableCell>
                    <TableCell align="right">
                      <Button
                        size="small"
                        variant="outlined"
                        startIcon={<EditRoundedIcon />}
                        onClick={() => openEdit(t)}
                      >
                        Xử lý
                      </Button>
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

      <Dialog open={Boolean(editingTicket)} onClose={() => setEditingTicket(null)} maxWidth="sm" fullWidth>
        <form onSubmit={handleSave}>
          <DialogTitle>Cập nhật tiến độ sửa chữa</DialogTitle>
          <DialogContent dividers>
            <Stack spacing={2} sx={{ mt: 0.5 }}>
              {errorMessage && <Alert severity="error">{errorMessage}</Alert>}
              <Typography variant="body2">
                <strong>{editingTicket?.title}</strong> — Phòng {editingTicket?.roomNumber} (
                {editingTicket?.buildingName})
              </Typography>
              <Grid container spacing={2}>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    select
                    label="Trạng thái"
                    size="small"
                    value={nextStatus}
                    onChange={(e) => setNextStatus(e.target.value as MaintenanceStatus)}
                    fullWidth
                  >
                    {Object.entries(MAINTENANCE_STATUS_MAP).map(([k, meta]) => (
                      <MenuItem key={k} value={k}>
                        {meta.label}
                      </MenuItem>
                    ))}
                  </TextField>
                </Grid>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    select
                    label="Ưu tiên"
                    size="small"
                    value={nextPriority}
                    onChange={(e) => setNextPriority(e.target.value as MaintenancePriority)}
                    fullWidth
                  >
                    {Object.entries(MAINTENANCE_PRIORITY_MAP).map(([k, meta]) => (
                      <MenuItem key={k} value={k}>
                        {meta.label}
                      </MenuItem>
                    ))}
                  </TextField>
                </Grid>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    label="Chi phí dự kiến (VNĐ)"
                    type="number"
                    size="small"
                    slotProps={{ htmlInput: { min: 0, step: 'any' } }}
                    value={estimatedCost}
                    onChange={(e) => setEstimatedCost(Number(e.target.value))}
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    label="Chi phí thực tế (VNĐ)"
                    type="number"
                    size="small"
                    slotProps={{ htmlInput: { min: 0, step: 'any' } }}
                    value={actualCost}
                    onChange={(e) => setActualCost(Number(e.target.value))}
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12 }}>
                  <TextField
                    label="Ghi chú xử lý (gửi thông báo tới Khách thuê)"
                    size="small"
                    multiline
                    minRows={2}
                    value={resolutionNotes}
                    onChange={(e) => setResolutionNotes(e.target.value)}
                    fullWidth
                  />
                </Grid>
              </Grid>
            </Stack>
          </DialogContent>
          <DialogActions sx={{ px: 3, py: 1.5 }}>
            <Button onClick={() => setEditingTicket(null)}>Hủy</Button>
            <Button type="submit" variant="contained" disabled={updateMutation.isPending}>
              {updateMutation.isPending ? 'Đang lưu...' : 'Lưu cập nhật'}
            </Button>
          </DialogActions>
        </form>
      </Dialog>
    </Stack>
  );
}
