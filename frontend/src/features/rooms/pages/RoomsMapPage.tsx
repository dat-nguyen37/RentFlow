import AddRoundedIcon from '@mui/icons-material/AddRounded';
import ApartmentRoundedIcon from '@mui/icons-material/ApartmentRounded';
import Inventory2RoundedIcon from '@mui/icons-material/Inventory2Rounded';
import MeetingRoomRoundedIcon from '@mui/icons-material/MeetingRoomRounded';
import PeopleAltRoundedIcon from '@mui/icons-material/PeopleAltRounded';
import PhotoCameraRoundedIcon from '@mui/icons-material/PhotoCameraRounded';
import PublicRoundedIcon from '@mui/icons-material/PublicRounded';
import SquareFootRoundedIcon from '@mui/icons-material/SquareFootRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardActionArea,
  CardContent,
  Chip,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  Grid2 as Grid,
  MenuItem,
  Stack,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
  Typography,
} from '@mui/material';
import { useEffect, useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useBuildingsQuery } from '@/features/buildings/hooks/useBuildings';
import { RoomDetailDrawer } from '@/features/rooms/components/RoomDetailDrawer';
import { RoomFormDialog } from '@/features/rooms/components/RoomFormDialog';
import {
  useBuildingRoomsQuery,
  useDeleteRoomMutation,
} from '@/features/rooms/hooks/useRooms';
import type { Room, RoomStatus } from '@/features/rooms/types/room.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { ROOM_STATUS_MAP } from '@/shared/constants/statusMaps';
import { formatVnd } from '@/shared/utils/format';

const STATUS_BORDER_COLORS: Record<RoomStatus, string> = {
  AVAILABLE: '#10b981',
  HOLDING: '#f59e0b',
  OCCUPIED: '#2563eb',
  MAINTENANCE: '#ef4444',
};

export function RoomsMapPage() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();

  const { data: buildings = [], isLoading: buildingsLoading } = useBuildingsQuery();

  const urlBuildingId = searchParams.get('buildingId');
  const [selectedBuildingId, setSelectedBuildingId] = useState<string>(urlBuildingId ?? '');
  const [statusFilter, setStatusFilter] = useState<RoomStatus | 'ALL'>('ALL');
  const [floorFilter, setFloorFilter] = useState<number | 'ALL'>('ALL');

  const [formOpen, setFormOpen] = useState(false);
  const [editingRoom, setEditingRoom] = useState<Room | null>(null);
  const [selectedRoomId, setSelectedRoomId] = useState<string | null>(null);
  const [deletingRoom, setDeletingRoom] = useState<Room | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  useEffect(() => {
    if (buildings.length === 0) return;
    if (urlBuildingId && buildings.some((b) => b.id === urlBuildingId)) {
      setSelectedBuildingId(urlBuildingId);
      return;
    }
    if (!selectedBuildingId || !buildings.some((b) => b.id === selectedBuildingId)) {
      setSelectedBuildingId(buildings[0].id);
    }
  }, [buildings, selectedBuildingId, urlBuildingId]);

  const activeBuilding = useMemo(
    () => buildings.find((b) => b.id === selectedBuildingId) ?? null,
    [buildings, selectedBuildingId],
  );

  const {
    data: rooms = [],
    isLoading: roomsLoading,
    error: roomsError,
  } = useBuildingRoomsQuery(selectedBuildingId || null, {
    status: statusFilter === 'ALL' ? undefined : statusFilter,
    floor: floorFilter === 'ALL' ? undefined : floorFilter,
  });

  const deleteRoomMutation = useDeleteRoomMutation(selectedBuildingId);

  const handleSelectBuilding = (nextId: string) => {
    setSelectedBuildingId(nextId);
    setFloorFilter('ALL');
    setStatusFilter('ALL');
    setSelectedRoomId(null);
    setSearchParams({ buildingId: nextId }, { replace: true });
  };

  const roomsByFloor = useMemo(() => {
    const groups = new Map<number, Room[]>();
    rooms.forEach((room) => {
      const existing = groups.get(room.floor) ?? [];
      existing.push(room);
      groups.set(room.floor, existing);
    });
    return Array.from(groups.entries()).sort(([a], [b]) => a - b);
  }, [rooms]);

  const floorOptions = useMemo(() => {
    const maxFloor = activeBuilding?.totalFloors ?? 1;
    return Array.from({ length: maxFloor }, (_, i) => i + 1);
  }, [activeBuilding]);

  const handleConfirmDeleteRoom = async () => {
    if (!deletingRoom) return;
    setActionError(null);
    try {
      await deleteRoomMutation.mutateAsync(deletingRoom.id);
      if (selectedRoomId === deletingRoom.id) {
        setSelectedRoomId(null);
      }
      setDeletingRoom(null);
    } catch (err) {
      setActionError(extractApiErrorMessage(err, 'Không thể xóa phòng trọ'));
      setDeletingRoom(null);
    }
  };

  if (buildingsLoading) {
    return (
      <Box className="py-16 flex justify-center">
        <CircularProgress />
      </Box>
    );
  }

  if (buildings.length === 0) {
    return (
      <Card variant="outlined" sx={{ borderRadius: 3, p: 5, textAlign: 'center' }}>
        <ApartmentRoundedIcon sx={{ fontSize: 48, color: 'text.disabled', mb: 1 }} />
        <Typography variant="h6" fontWeight={700} gutterBottom>
          Bạn chưa có khu trọ nào
        </Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2.5 }}>
          Hãy tạo khu trọ trước khi thiết lập sơ đồ phòng và tài sản bàn giao.
        </Typography>
        <Button variant="contained" onClick={() => navigate('/manage/buildings')}>
          Đi tới Quản lý Khu trọ
        </Button>
      </Card>
    );
  }

  return (
    <Stack spacing={3}>
      <Stack
        direction={{ xs: 'column', md: 'row' }}
        justifyContent="space-between"
        alignItems={{ xs: 'flex-start', md: 'center' }}
        spacing={2}
      >
        <Box>
          <Typography variant="h5" fontWeight={700}>
            Sơ đồ Phòng &amp; Tài sản bàn giao
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Chọn từng phòng để quản lý tài sản bàn giao, tải ảnh lên MinIO và bật/tắt đăng tin công khai.
          </Typography>
        </Box>

        <Stack direction="row" spacing={1.5} alignItems="center" flexWrap="wrap">
          <TextField
            select
            size="small"
            label="Chọn khu trọ"
            value={selectedBuildingId}
            onChange={(e) => handleSelectBuilding(e.target.value)}
            sx={{ minWidth: 240, bgcolor: 'white' }}
          >
            {buildings.map((b) => (
              <MenuItem key={b.id} value={b.id}>
                {b.name} ({b.code})
              </MenuItem>
            ))}
          </TextField>

          <Button
            variant="contained"
            startIcon={<AddRoundedIcon />}
            onClick={() => {
              setEditingRoom(null);
              setFormOpen(true);
            }}
          >
            Thêm phòng
          </Button>
        </Stack>
      </Stack>

      {activeBuilding && (
        <Card variant="outlined" sx={{ borderRadius: 3, p: 2 }}>
          <Stack
            direction={{ xs: 'column', lg: 'row' }}
            justifyContent="space-between"
            alignItems={{ xs: 'flex-start', lg: 'center' }}
            spacing={2}
          >
            <ToggleButtonGroup
              size="small"
              exclusive
              value={statusFilter}
              onChange={(_e, next) => {
                if (next !== null) setStatusFilter(next);
              }}
            >
              <ToggleButton value="ALL">Tất cả ({activeBuilding.totalRooms})</ToggleButton>
              <ToggleButton value="AVAILABLE">
                Còn trống ({activeBuilding.availableRooms})
              </ToggleButton>
              <ToggleButton value="OCCUPIED">
                Đang thuê ({activeBuilding.occupiedRooms})
              </ToggleButton>
              <ToggleButton value="HOLDING">
                Giữ chỗ ({activeBuilding.holdingRooms})
              </ToggleButton>
              <ToggleButton value="MAINTENANCE">
                Bảo trì ({activeBuilding.maintenanceRooms})
              </ToggleButton>
            </ToggleButtonGroup>

            <TextField
              select
              size="small"
              label="Lọc theo tầng"
              value={floorFilter}
              onChange={(e) =>
                setFloorFilter(e.target.value === 'ALL' ? 'ALL' : Number(e.target.value))
              }
              sx={{ minWidth: 150 }}
            >
              <MenuItem value="ALL">Tất cả các tầng</MenuItem>
              {floorOptions.map((floor) => (
                <MenuItem key={floor} value={floor}>
                  Tầng {floor}
                </MenuItem>
              ))}
            </TextField>
          </Stack>
        </Card>
      )}

      {actionError && (
        <Alert severity="error" onClose={() => setActionError(null)}>
          {actionError}
        </Alert>
      )}

      {roomsError && (
        <Alert severity="error">
          {extractApiErrorMessage(roomsError, 'Không thể tải danh sách phòng')}
        </Alert>
      )}

      {roomsLoading ? (
        <Box className="py-12 flex justify-center">
          <CircularProgress />
        </Box>
      ) : roomsByFloor.length === 0 ? (
        <Card variant="outlined" sx={{ borderRadius: 3, p: 5, textAlign: 'center' }}>
          <MeetingRoomRoundedIcon sx={{ fontSize: 48, color: 'text.disabled', mb: 1 }} />
          <Typography variant="h6" fontWeight={700} gutterBottom>
            Không có phòng nào phù hợp
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
            Hãy thêm phòng mới vào khu trọ hoặc thay đổi bộ lọc trạng thái/tầng.
          </Typography>
          <Button
            variant="contained"
            startIcon={<AddRoundedIcon />}
            onClick={() => {
              setEditingRoom(null);
              setFormOpen(true);
            }}
          >
            Thêm phòng mới
          </Button>
        </Card>
      ) : (
        <Stack spacing={3}>
          {roomsByFloor.map(([floor, floorRooms]) => (
            <Box key={floor}>
              <Stack direction="row" spacing={1} alignItems="center" sx={{ mb: 1.5 }}>
                <Chip label={`Tầng ${floor}`} color="primary" size="small" />
                <Typography variant="caption" color="text.secondary">
                  {floorRooms.length} phòng
                </Typography>
              </Stack>

              <Grid container spacing={2}>
                {floorRooms.map((room, index) => {
                  const statusMeta = ROOM_STATUS_MAP[room.status];
                  const accentColor = STATUS_BORDER_COLORS[room.status] ?? '#94a3b8';
                  const coverPhoto = room.photos[0];

                  return (
                    <Grid
                      size={{ xs: 12, sm: 6, md: 4, xl: 3 }}
                      key={room.id}
                      className="rf-stagger-item"
                      style={{ animationDelay: `${Math.min(index * 55, 360)}ms` }}
                    >
                      <Card
                        variant="outlined"
                        className="rf-card-interactive"
                        sx={{
                          borderRadius: 3.5,
                          borderTop: `4px solid ${accentColor}`,
                          overflow: 'hidden',
                          height: '100%',
                        }}
                      >
                        <CardActionArea
                          onClick={() => setSelectedRoomId(room.id)}
                          sx={{ height: '100%', display: 'flex', flexDirection: 'column', alignItems: 'stretch' }}
                        >
                          {coverPhoto && (
                            <Box className="overflow-hidden" sx={{ height: 126 }}>
                              <Box
                                component="img"
                                src={coverPhoto}
                                alt={`Phòng ${room.roomNumber}`}
                                className="rf-img-zoom"
                                sx={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }}
                              />
                            </Box>
                          )}
                          <CardContent sx={{ flex: 1 }}>
                            <Stack
                              direction="row"
                              justifyContent="space-between"
                              alignItems="center"
                              spacing={1}
                            >
                              <Typography variant="h6" fontWeight={700}>
                                {room.roomNumber}
                              </Typography>
                              <Chip
                                size="small"
                                label={statusMeta?.label ?? room.status}
                                color={statusMeta?.color ?? 'default'}
                              />
                            </Stack>

                            <Typography variant="subtitle1" fontWeight={700} color="primary.main" sx={{ mt: 1 }}>
                              {formatVnd(room.baseRent)}
                              <Typography component="span" variant="caption" color="text.secondary">
                                /tháng
                              </Typography>
                            </Typography>

                            <Stack direction="row" spacing={1.5} sx={{ mt: 1.25 }} color="text.secondary">
                              <Stack direction="row" spacing={0.4} alignItems="center">
                                <SquareFootRoundedIcon sx={{ fontSize: 15 }} />
                                <Typography variant="caption">{room.areaSqm} m²</Typography>
                              </Stack>
                              <Stack direction="row" spacing={0.4} alignItems="center">
                                <PeopleAltRoundedIcon sx={{ fontSize: 15 }} />
                                <Typography variant="caption">Tối đa {room.maxOccupants}</Typography>
                              </Stack>
                            </Stack>

                            <Stack direction="row" spacing={1} flexWrap="wrap" useFlexGap sx={{ mt: 1.5 }}>
                              <Chip
                                size="small"
                                variant="outlined"
                                icon={<Inventory2RoundedIcon />}
                                label={`${room.assetCount} tài sản`}
                              />
                              <Chip
                                size="small"
                                variant="outlined"
                                icon={<PhotoCameraRoundedIcon />}
                                label={`${room.photos.length} ảnh`}
                              />
                              {room.isListed && (
                                <Chip
                                  size="small"
                                  color="info"
                                  icon={<PublicRoundedIcon />}
                                  label="Công khai"
                                />
                              )}
                            </Stack>
                          </CardContent>
                        </CardActionArea>
                      </Card>
                    </Grid>
                  );
                })}
              </Grid>
            </Box>
          ))}
        </Stack>
      )}

      {activeBuilding && (
        <RoomFormDialog
          open={formOpen}
          buildingId={activeBuilding.id}
          totalFloors={activeBuilding.totalFloors}
          room={editingRoom}
          onClose={() => setFormOpen(false)}
        />
      )}

      {activeBuilding && (
        <RoomDetailDrawer
          roomId={selectedRoomId}
          buildingId={activeBuilding.id}
          onClose={() => setSelectedRoomId(null)}
          onEditRoom={(room) => {
            setEditingRoom(room);
            setFormOpen(true);
          }}
          onDeleteRoom={(room) => setDeletingRoom(room)}
        />
      )}

      <Dialog open={Boolean(deletingRoom)} onClose={() => setDeletingRoom(null)}>
        <DialogTitle>Xác nhận xóa phòng trọ</DialogTitle>
        <DialogContent>
          <DialogContentText>
            Bạn có chắc chắn muốn xóa phòng <strong>{deletingRoom?.roomNumber}</strong>? Toàn bộ danh mục
            tài sản bàn giao của phòng này cũng sẽ bị xóa.
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDeletingRoom(null)}>Hủy</Button>
          <Button
            color="error"
            variant="contained"
            disabled={deleteRoomMutation.isPending}
            onClick={handleConfirmDeleteRoom}
          >
            {deleteRoomMutation.isPending ? 'Đang xóa...' : 'Xác nhận xóa'}
          </Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}
