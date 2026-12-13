import AccountBalanceRoundedIcon from '@mui/icons-material/AccountBalanceRounded';
import AddRoundedIcon from '@mui/icons-material/AddRounded';
import ApartmentRoundedIcon from '@mui/icons-material/ApartmentRounded';
import BoltRoundedIcon from '@mui/icons-material/BoltRounded';
import DeleteOutlineRoundedIcon from '@mui/icons-material/DeleteOutlineRounded';
import EditRoundedIcon from '@mui/icons-material/EditRounded';
import LocationOnRoundedIcon from '@mui/icons-material/LocationOnRounded';
import MeetingRoomRoundedIcon from '@mui/icons-material/MeetingRoomRounded';
import SupervisorAccountRoundedIcon from '@mui/icons-material/SupervisorAccountRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardActions,
  CardContent,
  Chip,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  Divider,
  Grid2 as Grid,
  IconButton,
  LinearProgress,
  Stack,
  Tooltip,
  Typography,
} from '@mui/material';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuthStore } from '@/features/auth/store/authStore';
import { BuildingFormDialog } from '@/features/buildings/components/BuildingFormDialog';
import { BuildingStaffDialog } from '@/features/buildings/components/BuildingStaffDialog';
import { ServiceConfigDialog } from '@/features/buildings/components/ServiceConfigDialog';
import {
  useBuildingsQuery,
  useDeleteBuildingMutation,
} from '@/features/buildings/hooks/useBuildings';
import type { Building } from '@/features/buildings/types/building.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';

export function BuildingsPage() {
  const navigate = useNavigate();
  const user = useAuthStore((s) => s.user);
  const isOwner = user?.role === 'OWNER';

  const { data: buildings = [], isLoading, error } = useBuildingsQuery();
  const deleteMutation = useDeleteBuildingMutation();

  const [formOpen, setFormOpen] = useState(false);
  const [editingBuilding, setEditingBuilding] = useState<Building | null>(null);
  const [staffBuilding, setStaffBuilding] = useState<Building | null>(null);
  const [servicesBuilding, setServicesBuilding] = useState<Building | null>(null);
  const [deletingBuilding, setDeletingBuilding] = useState<Building | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  const handleOpenCreate = () => {
    setEditingBuilding(null);
    setFormOpen(true);
  };

  const handleOpenEdit = (building: Building) => {
    setEditingBuilding(building);
    setFormOpen(true);
  };

  const handleConfirmDelete = async () => {
    if (!deletingBuilding) return;
    setActionError(null);
    try {
      await deleteMutation.mutateAsync(deletingBuilding.id);
      setDeletingBuilding(null);
    } catch (err) {
      setActionError(extractApiErrorMessage(err, 'Không thể xóa khu trọ'));
      setDeletingBuilding(null);
    }
  };

  const totalRoomsAll = buildings.reduce((sum, b) => sum + b.totalRooms, 0);
  const occupiedAll = buildings.reduce((sum, b) => sum + b.occupiedRooms, 0);
  const availableAll = buildings.reduce((sum, b) => sum + b.availableRooms, 0);

  return (
    <Stack spacing={3}>
      <Stack
        direction={{ xs: 'column', sm: 'row' }}
        justifyContent="space-between"
        alignItems={{ xs: 'flex-start', sm: 'center' }}
        spacing={2}
      >
        <Box>
          <Typography variant="h5" fontWeight={700}>
            Quản lý Khu trọ &amp; Tòa nhà
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Quản lý danh sách khu trọ, tài khoản VietQR nhận tiền, phân quyền Quản lý khu và bảng giá dịch vụ.
          </Typography>
        </Box>

        {isOwner && (
          <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={handleOpenCreate}>
            Thêm khu trọ mới
          </Button>
        )}
      </Stack>

      <Grid container spacing={2}>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Tổng số khu trọ
              </Typography>
              <Typography variant="h4" fontWeight={700} color="primary.main">
                {buildings.length}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Tổng số phòng / Đang thuê
              </Typography>
              <Typography variant="h4" fontWeight={700}>
                {occupiedAll}{' '}
                <Typography component="span" variant="h6" color="text.secondary">
                  / {totalRoomsAll}
                </Typography>
              </Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Phòng còn trống
              </Typography>
              <Typography variant="h4" fontWeight={700} color="success.main">
                {availableAll}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
      </Grid>

      {actionError && (
        <Alert severity="error" onClose={() => setActionError(null)}>
          {actionError}
        </Alert>
      )}

      {error && (
        <Alert severity="error">
          {extractApiErrorMessage(error, 'Không thể tải danh sách khu trọ')}
        </Alert>
      )}

      {isLoading ? (
        <Box className="py-12 flex justify-center">
          <CircularProgress />
        </Box>
      ) : buildings.length === 0 ? (
        <Card variant="outlined" sx={{ borderRadius: 3, p: 5, textAlign: 'center' }}>
          <ApartmentRoundedIcon sx={{ fontSize: 48, color: 'text.disabled', mb: 1 }} />
          <Typography variant="h6" fontWeight={700} gutterBottom>
            Chưa có khu trọ nào
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2.5 }}>
            {isOwner
              ? 'Hãy tạo khu trọ đầu tiên để thiết lập sơ đồ phòng và bảng giá điện nước.'
              : 'Bạn chưa được Chủ trọ phân công quản lý khu trọ nào.'}
          </Typography>
          {isOwner && (
            <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={handleOpenCreate}>
              Tạo khu trọ đầu tiên
            </Button>
          )}
        </Card>
      ) : (
        <Grid container spacing={2.5}>
          {buildings.map((building, index) => {
            const occupancyRate =
              building.totalRooms > 0
                ? Math.round((building.occupiedRooms / building.totalRooms) * 100)
                : 0;
            const hasVietQr = Boolean(building.bankCode && building.bankAccountNumber);

            return (
              <Grid
                size={{ xs: 12, lg: 6 }}
                key={building.id}
                className="rf-stagger-item"
                style={{ animationDelay: `${Math.min(index * 70, 350)}ms` }}
              >
                <Card
                  variant="outlined"
                  className="rf-card-interactive"
                  sx={{
                    borderRadius: 3.5,
                    height: '100%',
                    display: 'flex',
                    flexDirection: 'column',
                  }}
                >
                  <CardContent sx={{ flex: 1 }}>
                    <Stack direction="row" justifyContent="space-between" alignItems="flex-start" spacing={1}>
                      <Box>
                        <Stack direction="row" spacing={1} alignItems="center" flexWrap="wrap">
                          <Typography variant="h6" fontWeight={700}>
                            {building.name}
                          </Typography>
                          <Chip label={building.code} size="small" color="primary" variant="outlined" />
                        </Stack>
                        <Stack direction="row" spacing={0.5} alignItems="center" sx={{ mt: 0.75 }}>
                          <LocationOnRoundedIcon sx={{ fontSize: 16, color: 'text.secondary' }} />
                          <Typography variant="body2" color="text.secondary">
                            {[building.address, building.ward, building.district, building.city]
                              .filter(Boolean)
                              .join(', ')}
                          </Typography>
                        </Stack>
                      </Box>

                      {isOwner && (
                        <Stack direction="row" spacing={0.5}>
                          <Tooltip title="Sửa thông tin & VietQR">
                            <IconButton size="small" onClick={() => handleOpenEdit(building)}>
                              <EditRoundedIcon fontSize="small" />
                            </IconButton>
                          </Tooltip>
                          <Tooltip title="Xóa khu trọ">
                            <IconButton
                              size="small"
                              color="error"
                              onClick={() => setDeletingBuilding(building)}
                            >
                              <DeleteOutlineRoundedIcon fontSize="small" />
                            </IconButton>
                          </Tooltip>
                        </Stack>
                      )}
                    </Stack>

                    <Stack direction="row" spacing={1} flexWrap="wrap" useFlexGap sx={{ mt: 2 }}>
                      <Chip size="small" label={`${building.totalFloors} tầng`} variant="outlined" />
                      <Chip
                        size="small"
                        label={`Chốt sổ ngày ${building.billingDay} • Hạn +${building.paymentDueDays} ngày`}
                        variant="outlined"
                      />
                      <Chip
                        size="small"
                        icon={<AccountBalanceRoundedIcon />}
                        color={hasVietQr ? 'success' : 'warning'}
                        variant={hasVietQr ? 'filled' : 'outlined'}
                        label={
                          hasVietQr
                            ? `VietQR: ${building.bankCode} • ${building.bankAccountNumber}`
                            : 'Chưa cấu hình VietQR'
                        }
                      />
                    </Stack>

                    <Box sx={{ mt: 2.5 }}>
                      <Stack direction="row" justifyContent="space-between" sx={{ mb: 0.75 }}>
                        <Typography variant="caption" color="text.secondary" fontWeight={600}>
                          Tỷ lệ lấp đầy ({building.occupiedRooms}/{building.totalRooms} phòng)
                        </Typography>
                        <Typography variant="caption" fontWeight={700} color="primary.main">
                          {occupancyRate}%
                        </Typography>
                      </Stack>
                      <LinearProgress
                        variant="determinate"
                        value={occupancyRate}
                        sx={{ height: 7, borderRadius: 4, bgcolor: 'grey.200' }}
                      />
                      <Stack direction="row" spacing={1.5} sx={{ mt: 1 }} flexWrap="wrap">
                        <Typography variant="caption" color="success.main">
                          Trống: <strong>{building.availableRooms}</strong>
                        </Typography>
                        <Typography variant="caption" color="primary.main">
                          Đang thuê: <strong>{building.occupiedRooms}</strong>
                        </Typography>
                        <Typography variant="caption" color="warning.main">
                          Giữ chỗ: <strong>{building.holdingRooms}</strong>
                        </Typography>
                        <Typography variant="caption" color="error.main">
                          Bảo trì: <strong>{building.maintenanceRooms}</strong>
                        </Typography>
                      </Stack>
                    </Box>
                  </CardContent>

                  <Divider />

                  <CardActions sx={{ px: 2, py: 1.25, justifyContent: 'space-between', flexWrap: 'wrap', gap: 1 }}>
                    <Stack direction="row" spacing={1} flexWrap="wrap">
                      <Button
                        size="small"
                        variant="outlined"
                        startIcon={<BoltRoundedIcon />}
                        onClick={() => setServicesBuilding(building)}
                      >
                        Bảng giá dịch vụ
                      </Button>
                      <Button
                        size="small"
                        variant="outlined"
                        startIcon={<SupervisorAccountRoundedIcon />}
                        onClick={() => setStaffBuilding(building)}
                      >
                        Quản lý khu
                      </Button>
                    </Stack>
                    <Button
                      size="small"
                      variant="contained"
                      startIcon={<MeetingRoomRoundedIcon />}
                      onClick={() => navigate(`/manage/rooms?buildingId=${building.id}`)}
                    >
                      Sơ đồ phòng
                    </Button>
                  </CardActions>
                </Card>
              </Grid>
            );
          })}
        </Grid>
      )}

      <BuildingFormDialog
        open={formOpen}
        building={editingBuilding}
        onClose={() => setFormOpen(false)}
      />

      <BuildingStaffDialog
        building={staffBuilding}
        isOwner={isOwner}
        onClose={() => setStaffBuilding(null)}
      />

      <ServiceConfigDialog
        building={servicesBuilding}
        onClose={() => setServicesBuilding(null)}
      />

      <Dialog open={Boolean(deletingBuilding)} onClose={() => setDeletingBuilding(null)}>
        <DialogTitle>Xác nhận xóa khu trọ</DialogTitle>
        <DialogContent>
          <DialogContentText>
            Bạn có chắc chắn muốn xóa khu trọ <strong>{deletingBuilding?.name}</strong>? Hành động này
            chỉ thành công khi khu trọ không còn phòng đang cho thuê và sẽ xóa toàn bộ phòng trống cùng
            cấu hình dịch vụ bên trong.
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDeletingBuilding(null)}>Hủy</Button>
          <Button
            color="error"
            variant="contained"
            disabled={deleteMutation.isPending}
            onClick={handleConfirmDelete}
          >
            {deleteMutation.isPending ? 'Đang xóa...' : 'Xác nhận xóa'}
          </Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}
