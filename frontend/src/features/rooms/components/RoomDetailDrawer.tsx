import AddPhotoAlternateRoundedIcon from '@mui/icons-material/AddPhotoAlternateRounded';
import AddRoundedIcon from '@mui/icons-material/AddRounded';
import CloseRoundedIcon from '@mui/icons-material/CloseRounded';
import DeleteOutlineRoundedIcon from '@mui/icons-material/DeleteOutlineRounded';
import EditRoundedIcon from '@mui/icons-material/EditRounded';
import Inventory2RoundedIcon from '@mui/icons-material/Inventory2Rounded';
import PhotoLibraryRoundedIcon from '@mui/icons-material/PhotoLibraryRounded';
import PublicRoundedIcon from '@mui/icons-material/PublicRounded';
import StarRoundedIcon from '@mui/icons-material/StarRounded';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Divider,
  Drawer,
  FormControlLabel,
  Grid2 as Grid,
  IconButton,
  LinearProgress,
  MenuItem,
  Stack,
  Switch,
  Tab,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Tabs,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import { useCallback, useEffect, useState, type ChangeEvent, type FormEvent } from 'react';
import { roomsApi } from '@/features/rooms/api/rooms.api';
import {
  useCreateRoomAssetMutation,
  useDeleteRoomAssetMutation,
  useRoomAssetsQuery,
  useRoomDetailQuery,
  useUpdateRoomAssetMutation,
  useUpdateRoomListingMutation,
  useUpdateRoomPhotosMutation,
} from '@/features/rooms/hooks/useRooms';
import type {
  AssetCondition,
  Room,
  RoomAsset,
  RoomAssetPayload,
} from '@/features/rooms/types/room.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import {
  ASSET_CATEGORY_LABELS,
  ASSET_CONDITION_MAP,
  ROOM_STATUS_MAP,
} from '@/shared/constants/statusMaps';
import { usePresignedUpload } from '@/shared/hooks/usePresignedUpload';
import { formatVnd } from '@/shared/utils/format';

interface RoomDetailDrawerProps {
  roomId: string | null;
  buildingId: string;
  onClose: () => void;
  onEditRoom: (room: Room) => void;
  onDeleteRoom: (room: Room) => void;
}

const DEFAULT_ASSET_FORM: RoomAssetPayload = {
  name: '',
  category: 'APPLIANCE',
  quantity: 1,
  condition: 'GOOD',
  purchaseValue: 0,
  compensationValue: 0,
  notes: '',
};

export function RoomDetailDrawer({
  roomId,
  buildingId,
  onClose,
  onEditRoom,
  onDeleteRoom,
}: RoomDetailDrawerProps) {
  const [activeTab, setActiveTab] = useState(0);
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  // Listing tab local state
  const [isListed, setIsListed] = useState(false);
  const [listingTitle, setListingTitle] = useState('');
  const [description, setDescription] = useState('');

  // Asset tab local state
  const [showAssetForm, setShowAssetForm] = useState(false);
  const [editingAsset, setEditingAsset] = useState<RoomAsset | null>(null);
  const [assetForm, setAssetForm] = useState<RoomAssetPayload>(DEFAULT_ASSET_FORM);

  const { data: room, isLoading: roomLoading } = useRoomDetailQuery(roomId);
  const { data: assets = [], isLoading: assetsLoading } = useRoomAssetsQuery(roomId);

  const updateListingMutation = useUpdateRoomListingMutation(buildingId);
  const updatePhotosMutation = useUpdateRoomPhotosMutation(buildingId);
  const createAssetMutation = useCreateRoomAssetMutation(roomId ?? '', buildingId);
  const updateAssetMutation = useUpdateRoomAssetMutation(roomId ?? '');
  const deleteAssetMutation = useDeleteRoomAssetMutation(roomId ?? '', buildingId);

  useEffect(() => {
    if (room) {
      setIsListed(room.isListed);
      setListingTitle(room.listingTitle ?? '');
      setDescription(room.description ?? '');
    }
  }, [room]);

  useEffect(() => {
    setFeedback(null);
    setShowAssetForm(false);
    setEditingAsset(null);
  }, [roomId]);

  const requestPresignedUrl = useCallback(
    async ({ fileName, contentType }: { fileName: string; contentType: string }) => {
      if (!roomId) {
        throw new Error('Không xác định được phòng');
      }
      return roomsApi.createPresignedPhotoUpload(roomId, { fileName, contentType });
    },
    [roomId],
  );

  const {
    uploadFiles,
    isUploading,
    progress: uploadProgress,
    error: uploadError,
  } = usePresignedUpload({
    requestPresignedUrl,
    compress: true,
    compressOptions: { maxWidthOrHeight: 1600, quality: 0.82 },
  });

  const handleSaveListing = async (event: FormEvent) => {
    event.preventDefault();
    if (!room) return;
    setFeedback(null);
    try {
      await updateListingMutation.mutateAsync({
        roomId: room.id,
        payload: {
          isListed,
          listingTitle: listingTitle.trim() || undefined,
          description: description.trim() || undefined,
        },
      });
      setFeedback({ type: 'success', text: 'Đã cập nhật cấu hình đăng tin công khai' });
    } catch (err) {
      setFeedback({
        type: 'error',
        text: extractApiErrorMessage(err, 'Không thể cập nhật trạng thái đăng tin'),
      });
    }
  };

  const handleOpenCreateAsset = () => {
    setEditingAsset(null);
    setAssetForm(DEFAULT_ASSET_FORM);
    setShowAssetForm(true);
    setFeedback(null);
  };

  const handleOpenEditAsset = (asset: RoomAsset) => {
    setEditingAsset(asset);
    setAssetForm({
      name: asset.name,
      category: asset.category,
      quantity: asset.quantity,
      condition: asset.condition,
      purchaseValue: asset.purchaseValue,
      compensationValue: asset.compensationValue,
      notes: asset.notes ?? '',
    });
    setShowAssetForm(true);
    setFeedback(null);
  };

  const handleSaveAsset = async (event: FormEvent) => {
    event.preventDefault();
    if (!room) return;
    setFeedback(null);

    const payload: RoomAssetPayload = {
      ...assetForm,
      quantity: Number(assetForm.quantity) || 1,
      purchaseValue: Number(assetForm.purchaseValue) || 0,
      compensationValue: Number(assetForm.compensationValue) || 0,
    };

    try {
      if (editingAsset) {
        await updateAssetMutation.mutateAsync({ assetId: editingAsset.id, payload });
        setFeedback({ type: 'success', text: 'Đã cập nhật tài sản phòng' });
      } else {
        await createAssetMutation.mutateAsync(payload);
        setFeedback({ type: 'success', text: 'Đã thêm tài sản bàn giao vào phòng' });
      }
      setShowAssetForm(false);
      setEditingAsset(null);
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể lưu tài sản phòng') });
    }
  };

  const handleDeleteAsset = async (assetId: string) => {
    setFeedback(null);
    try {
      await deleteAssetMutation.mutateAsync(assetId);
      setFeedback({ type: 'success', text: 'Đã xóa tài sản khỏi danh mục bàn giao' });
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể xóa tài sản') });
    }
  };

  const handleSelectPhotos = async (event: ChangeEvent<HTMLInputElement>) => {
    const fileList = event.target.files;
    if (!fileList || fileList.length === 0 || !room) return;
    setFeedback(null);

    try {
      const uploaded = await uploadFiles(Array.from(fileList));
      const nextPhotos = [...room.photos, ...uploaded.map((item) => item.publicUrl)];
      await updatePhotosMutation.mutateAsync({ roomId: room.id, photos: nextPhotos });
      setFeedback({
        type: 'success',
        text: `Đã nén và tải lên thành công ${uploaded.length} ảnh phòng`,
      });
    } catch (err) {
      setFeedback({
        type: 'error',
        text: extractApiErrorMessage(err, 'Tải ảnh phòng lên MinIO thất bại'),
      });
    } finally {
      event.target.value = '';
    }
  };

  const handleRemovePhoto = async (photoUrl: string) => {
    if (!room) return;
    setFeedback(null);
    try {
      const nextPhotos = room.photos.filter((url) => url !== photoUrl);
      await updatePhotosMutation.mutateAsync({ roomId: room.id, photos: nextPhotos });
      setFeedback({ type: 'success', text: 'Đã gỡ ảnh khỏi bộ sưu tập phòng' });
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể cập nhật ảnh phòng') });
    }
  };

  const handleSetCoverPhoto = async (photoUrl: string) => {
    if (!room) return;
    const nextPhotos = [photoUrl, ...room.photos.filter((url) => url !== photoUrl)];
    await updatePhotosMutation.mutateAsync({ roomId: room.id, photos: nextPhotos });
    setFeedback({ type: 'success', text: 'Đã đặt làm ảnh bìa phòng' });
  };

  const statusMeta = room ? ROOM_STATUS_MAP[room.status] : null;
  const totalCompensationValue = assets.reduce(
    (sum, item) => sum + Number(item.compensationValue) * item.quantity,
    0,
  );

  return (
    <Drawer
      anchor="right"
      open={Boolean(roomId)}
      onClose={onClose}
      PaperProps={{ sx: { width: { xs: '100%', sm: 600, md: 680 } } }}
    >
      <Box className="h-full flex flex-col">
        <Box className="px-5 py-4 flex items-center justify-between border-b border-slate-200 bg-white">
          <Box>
            <Stack direction="row" spacing={1} alignItems="center">
              <Typography variant="h6" fontWeight={700}>
                {room ? `Phòng ${room.roomNumber}` : 'Chi tiết phòng'}
              </Typography>
              {statusMeta && <Chip label={statusMeta.label} color={statusMeta.color} size="small" />}
              {room?.isListed && (
                <Chip
                  label="Đang đăng tin"
                  color="info"
                  variant="outlined"
                  size="small"
                  icon={<PublicRoundedIcon />}
                />
              )}
            </Stack>
            {room && (
              <Typography variant="caption" color="text.secondary">
                Tầng {room.floor} • {room.areaSqm} m² • Tối đa {room.maxOccupants} người • Giá thuê{' '}
                <strong>{formatVnd(room.baseRent)}</strong>
              </Typography>
            )}
          </Box>
          <Stack direction="row" spacing={0.5}>
            {room && (
              <>
                <Tooltip title="Chỉnh sửa thông số phòng">
                  <IconButton size="small" onClick={() => onEditRoom(room)}>
                    <EditRoundedIcon fontSize="small" />
                  </IconButton>
                </Tooltip>
                <Tooltip title="Xóa phòng">
                  <IconButton size="small" color="error" onClick={() => onDeleteRoom(room)}>
                    <DeleteOutlineRoundedIcon fontSize="small" />
                  </IconButton>
                </Tooltip>
              </>
            )}
            <IconButton onClick={onClose}>
              <CloseRoundedIcon />
            </IconButton>
          </Stack>
        </Box>

        <Tabs
          value={activeTab}
          onChange={(_e, next) => setActiveTab(next)}
          variant="fullWidth"
          sx={{ borderBottom: 1, borderColor: 'divider', bgcolor: 'grey.50' }}
        >
          <Tab icon={<PublicRoundedIcon fontSize="small" />} iconPosition="start" label="Thông tin & Tin đăng" />
          <Tab
            icon={<Inventory2RoundedIcon fontSize="small" />}
            iconPosition="start"
            label={`Tài sản (${assets.length})`}
          />
          <Tab
            icon={<PhotoLibraryRoundedIcon fontSize="small" />}
            iconPosition="start"
            label={`Ảnh phòng (${room?.photos.length ?? 0})`}
          />
        </Tabs>

        <Box className="flex-1 overflow-y-auto p-5">
          {feedback && (
            <Alert severity={feedback.type} onClose={() => setFeedback(null)} sx={{ mb: 2 }}>
              {feedback.text}
            </Alert>
          )}

          {roomLoading || !room ? (
            <Box className="py-12 flex justify-center">
              <CircularProgress />
            </Box>
          ) : (
            <>
              {/* TAB 0: INFO & PUBLIC LISTING */}
              {activeTab === 0 && (
                <Stack spacing={3}>
                  <Grid container spacing={1.5}>
                    <Grid size={{ xs: 6 }}>
                      <Box className="p-3 rounded-xl bg-slate-50 border border-slate-200">
                        <Typography variant="caption" color="text.secondary">
                          Giá thuê cơ bản
                        </Typography>
                        <Typography variant="subtitle1" fontWeight={700} color="primary.main">
                          {formatVnd(room.baseRent)}
                        </Typography>
                      </Box>
                    </Grid>
                    <Grid size={{ xs: 6 }}>
                      <Box className="p-3 rounded-xl bg-slate-50 border border-slate-200">
                        <Typography variant="caption" color="text.secondary">
                          Tiền cọc mặc định
                        </Typography>
                        <Typography variant="subtitle1" fontWeight={700}>
                          {formatVnd(room.defaultDeposit)}
                        </Typography>
                      </Box>
                    </Grid>
                  </Grid>

                  <Box>
                    <Typography variant="subtitle2" fontWeight={700} gutterBottom>
                      Tiện ích trong phòng
                    </Typography>
                    {room.amenities.length === 0 ? (
                      <Typography variant="body2" color="text.secondary">
                        Chưa gắn tiện ích nào. Nhấn biểu tượng Sửa ở góc trên để bổ sung.
                      </Typography>
                    ) : (
                      <Stack direction="row" spacing={1} flexWrap="wrap" useFlexGap>
                        {room.amenities.map((amenity) => (
                          <Chip key={amenity} label={amenity} size="small" variant="outlined" />
                        ))}
                      </Stack>
                    )}
                  </Box>

                  <Divider />

                  <Box component="form" onSubmit={handleSaveListing}>
                    <Stack spacing={2}>
                      <Box>
                        <Typography variant="subtitle2" fontWeight={700}>
                          Cấu hình Đăng tin công khai (Public Marketplace)
                        </Typography>
                        <Typography variant="caption" color="text.secondary">
                          Khi bật, khách tìm phòng có thể xem ảnh, giá thuê và gửi yêu cầu xem/đặt giữ chỗ.
                        </Typography>
                      </Box>

                      <FormControlLabel
                        control={
                          <Switch
                            checked={isListed}
                            disabled={room.status === 'OCCUPIED'}
                            onChange={(e) => setIsListed(e.target.checked)}
                          />
                        }
                        label={
                          room.status === 'OCCUPIED'
                            ? 'Phòng đang có người thuê — không thể bật đăng tin công khai'
                            : isListed
                              ? 'Đang hiển thị công khai trên Marketplace'
                              : 'Đang ẩn khỏi Marketplace'
                        }
                      />

                      <TextField
                        label="Tiêu đề tin đăng"
                        placeholder={`Phòng ${room.roomNumber} - ${room.areaSqm}m² đầy đủ nội thất`}
                        value={listingTitle}
                        onChange={(e) => setListingTitle(e.target.value)}
                        size="small"
                        fullWidth
                      />

                      <TextField
                        label="Mô tả hiển thị cho khách tìm phòng"
                        value={description}
                        onChange={(e) => setDescription(e.target.value)}
                        multiline
                        minRows={3}
                        size="small"
                        fullWidth
                      />

                      <Box>
                        <Button
                          type="submit"
                          variant="contained"
                          disabled={updateListingMutation.isPending}
                        >
                          {updateListingMutation.isPending ? 'Đang lưu...' : 'Lưu cấu hình đăng tin'}
                        </Button>
                      </Box>
                    </Stack>
                  </Box>
                </Stack>
              )}

              {/* TAB 1: ROOM ASSETS */}
              {activeTab === 1 && (
                <Stack spacing={2.5}>
                  <Stack direction="row" justifyContent="space-between" alignItems="center">
                    <Box>
                      <Typography variant="subtitle2" fontWeight={700}>
                        Danh mục tài sản bàn giao
                      </Typography>
                      <Typography variant="caption" color="text.secondary">
                        Tổng giá trị đền bù quy đổi: <strong>{formatVnd(totalCompensationValue)}</strong>
                      </Typography>
                    </Box>
                    {!showAssetForm && (
                      <Button
                        size="small"
                        variant="contained"
                        startIcon={<AddRoundedIcon />}
                        onClick={handleOpenCreateAsset}
                      >
                        Thêm tài sản
                      </Button>
                    )}
                  </Stack>

                  {showAssetForm && (
                    <Box
                      component="form"
                      onSubmit={handleSaveAsset}
                      className="p-4 rounded-xl bg-slate-50 border border-slate-200"
                    >
                      <Typography variant="subtitle2" fontWeight={700} sx={{ mb: 1.5 }}>
                        {editingAsset ? `Sửa tài sản: ${editingAsset.name}` : 'Thêm tài sản bàn giao'}
                      </Typography>
                      <Grid container spacing={1.5}>
                        <Grid size={{ xs: 12, sm: 7 }}>
                          <TextField
                            label="Tên tài sản"
                            placeholder="VD: Máy lạnh Daikin 1HP"
                            size="small"
                            value={assetForm.name}
                            onChange={(e) =>
                              setAssetForm((prev) => ({ ...prev, name: e.target.value }))
                            }
                            required
                            fullWidth
                          />
                        </Grid>
                        <Grid size={{ xs: 12, sm: 5 }}>
                          <TextField
                            select
                            label="Danh mục"
                            size="small"
                            value={assetForm.category}
                            onChange={(e) =>
                              setAssetForm((prev) => ({ ...prev, category: e.target.value }))
                            }
                            fullWidth
                          >
                            {Object.entries(ASSET_CATEGORY_LABELS).map(([key, label]) => (
                              <MenuItem key={key} value={key}>
                                {label}
                              </MenuItem>
                            ))}
                          </TextField>
                        </Grid>
                        <Grid size={{ xs: 6, sm: 4 }}>
                          <TextField
                            label="Số lượng"
                            type="number"
                            size="small"
                            slotProps={{ htmlInput: { min: 1 } }}
                            value={assetForm.quantity}
                            onChange={(e) =>
                              setAssetForm((prev) => ({ ...prev, quantity: Number(e.target.value) }))
                            }
                            required
                            fullWidth
                          />
                        </Grid>
                        <Grid size={{ xs: 6, sm: 8 }}>
                          <TextField
                            select
                            label="Tình trạng hiện tại"
                            size="small"
                            value={assetForm.condition}
                            onChange={(e) =>
                              setAssetForm((prev) => ({
                                ...prev,
                                condition: e.target.value as AssetCondition,
                              }))
                            }
                            fullWidth
                          >
                            {Object.entries(ASSET_CONDITION_MAP).map(([key, meta]) => (
                              <MenuItem key={key} value={key}>
                                {meta.label}
                              </MenuItem>
                            ))}
                          </TextField>
                        </Grid>
                        <Grid size={{ xs: 12, sm: 6 }}>
                          <TextField
                            label="Giá mua (VNĐ)"
                            type="number"
                            size="small"
                            slotProps={{ htmlInput: { min: 0, step: 50000 } }}
                            value={assetForm.purchaseValue}
                            onChange={(e) =>
                              setAssetForm((prev) => ({
                                ...prev,
                                purchaseValue: Number(e.target.value),
                              }))
                            }
                            required
                            fullWidth
                          />
                        </Grid>
                        <Grid size={{ xs: 12, sm: 6 }}>
                          <TextField
                            label="Giá đền bù khi hư/mất (VNĐ)"
                            type="number"
                            size="small"
                            slotProps={{ htmlInput: { min: 0, step: 50000 } }}
                            value={assetForm.compensationValue}
                            onChange={(e) =>
                              setAssetForm((prev) => ({
                                ...prev,
                                compensationValue: Number(e.target.value),
                              }))
                            }
                            required
                            fullWidth
                          />
                        </Grid>
                        <Grid size={{ xs: 12 }}>
                          <TextField
                            label="Ghi chú (số serial, tình trạng cụ thể...)"
                            size="small"
                            value={assetForm.notes ?? ''}
                            onChange={(e) =>
                              setAssetForm((prev) => ({ ...prev, notes: e.target.value }))
                            }
                            fullWidth
                          />
                        </Grid>
                      </Grid>
                      <Stack direction="row" spacing={1} justifyContent="flex-end" sx={{ mt: 2 }}>
                        <Button
                          size="small"
                          onClick={() => {
                            setShowAssetForm(false);
                            setEditingAsset(null);
                          }}
                        >
                          Hủy
                        </Button>
                        <Button
                          type="submit"
                          variant="contained"
                          size="small"
                          disabled={createAssetMutation.isPending || updateAssetMutation.isPending}
                        >
                          {editingAsset ? 'Cập nhật' : 'Thêm tài sản'}
                        </Button>
                      </Stack>
                    </Box>
                  )}

                  {assetsLoading ? (
                    <Box className="py-8 flex justify-center">
                      <CircularProgress size={24} />
                    </Box>
                  ) : assets.length === 0 ? (
                    <Box className="py-8 text-center border border-dashed border-slate-300 rounded-xl">
                      <Typography variant="body2" color="text.secondary">
                        Chưa có tài sản nào được khai báo trong phòng này.
                      </Typography>
                    </Box>
                  ) : (
                    <TableContainer className="border border-slate-200 rounded-xl">
                      <Table size="small">
                        <TableHead sx={{ bgcolor: 'grey.50' }}>
                          <TableRow>
                            <TableCell>Tài sản</TableCell>
                            <TableCell align="center">SL</TableCell>
                            <TableCell>Tình trạng</TableCell>
                            <TableCell align="right">Đền bù</TableCell>
                            <TableCell align="right">Thao tác</TableCell>
                          </TableRow>
                        </TableHead>
                        <TableBody>
                          {assets.map((asset) => {
                            const cond = ASSET_CONDITION_MAP[asset.condition];
                            return (
                              <TableRow key={asset.id} hover>
                                <TableCell>
                                  <Typography variant="body2" fontWeight={600}>
                                    {asset.name}
                                  </Typography>
                                  <Typography variant="caption" color="text.secondary">
                                    {ASSET_CATEGORY_LABELS[asset.category] ?? asset.category}
                                    {asset.notes ? ` • ${asset.notes}` : ''}
                                  </Typography>
                                </TableCell>
                                <TableCell align="center">{asset.quantity}</TableCell>
                                <TableCell>
                                  <Chip
                                    size="small"
                                    label={cond?.label ?? asset.condition}
                                    color={cond?.color ?? 'default'}
                                  />
                                </TableCell>
                                <TableCell align="right">
                                  <Typography variant="body2" fontWeight={600}>
                                    {formatVnd(asset.compensationValue)}
                                  </Typography>
                                </TableCell>
                                <TableCell align="right">
                                  <IconButton size="small" onClick={() => handleOpenEditAsset(asset)}>
                                    <EditRoundedIcon fontSize="small" />
                                  </IconButton>
                                  <IconButton
                                    size="small"
                                    color="error"
                                    disabled={deleteAssetMutation.isPending}
                                    onClick={() => handleDeleteAsset(asset.id)}
                                  >
                                    <DeleteOutlineRoundedIcon fontSize="small" />
                                  </IconButton>
                                </TableCell>
                              </TableRow>
                            );
                          })}
                        </TableBody>
                      </Table>
                    </TableContainer>
                  )}
                </Stack>
              )}

              {/* TAB 2: ROOM PHOTOS (MINIO PRESIGNED UPLOAD) */}
              {activeTab === 2 && (
                <Stack spacing={2.5}>
                  <Box className="p-4 rounded-xl bg-slate-50 border border-dashed border-slate-300 text-center">
                    <AddPhotoAlternateRoundedIcon sx={{ fontSize: 36, color: 'primary.main', mb: 0.5 }} />
                    <Typography variant="subtitle2" fontWeight={700}>
                      Tải ảnh phòng trực tiếp lên MinIO (Presigned URL)
                    </Typography>
                    <Typography variant="caption" color="text.secondary" display="block" sx={{ mb: 1.5 }}>
                      Ảnh được tự động nén phía trình duyệt (tối đa 1600px, WebP/JPEG) trước khi tải lên.
                    </Typography>

                    <Button
                      component="label"
                      variant="contained"
                      size="small"
                      disabled={isUploading || updatePhotosMutation.isPending}
                    >
                      {isUploading ? `Đang tải lên (${uploadProgress}%)...` : 'Chọn ảnh để tải lên'}
                      <input
                        type="file"
                        hidden
                        multiple
                        accept="image/jpeg,image/png,image/webp"
                        onChange={handleSelectPhotos}
                      />
                    </Button>

                    {isUploading && (
                      <LinearProgress
                        variant="determinate"
                        value={uploadProgress}
                        sx={{ mt: 2, borderRadius: 2 }}
                      />
                    )}
                    {uploadError && (
                      <Alert severity="error" sx={{ mt: 1.5, textAlign: 'left' }}>
                        {uploadError}
                      </Alert>
                    )}
                  </Box>

                  {room.photos.length === 0 ? (
                    <Typography variant="body2" color="text.secondary" textAlign="center" className="py-6">
                      Chưa có ảnh nào cho phòng này. Hãy tải lên ít nhất 2-3 ảnh thật để đăng tin hiệu quả.
                    </Typography>
                  ) : (
                    <Grid container spacing={1.5}>
                      {room.photos.map((photoUrl, idx) => (
                        <Grid size={{ xs: 12, sm: 6 }} key={photoUrl}>
                          <Box className="relative rounded-xl overflow-hidden border border-slate-200 bg-slate-100 group">
                            <Box
                              component="img"
                              src={photoUrl}
                              alt={`Ảnh phòng ${room.roomNumber} #${idx + 1}`}
                              sx={{ width: '100%', height: 170, objectFit: 'cover', display: 'block' }}
                            />
                            {idx === 0 && (
                              <Chip
                                label="Ảnh bìa"
                                size="small"
                                color="primary"
                                sx={{ position: 'absolute', top: 8, left: 8 }}
                              />
                            )}
                            <Stack
                              direction="row"
                              spacing={0.5}
                              sx={{
                                position: 'absolute',
                                top: 8,
                                right: 8,
                                bgcolor: 'rgba(15,23,42,0.72)',
                                borderRadius: 2,
                                p: 0.25,
                              }}
                            >
                              {idx > 0 && (
                                <Tooltip title="Đặt làm ảnh bìa">
                                  <IconButton
                                    size="small"
                                    sx={{ color: '#fbbf24' }}
                                    onClick={() => handleSetCoverPhoto(photoUrl)}
                                  >
                                    <StarRoundedIcon fontSize="small" />
                                  </IconButton>
                                </Tooltip>
                              )}
                              <Tooltip title="Gỡ ảnh">
                                <IconButton
                                  size="small"
                                  sx={{ color: '#f87171' }}
                                  onClick={() => handleRemovePhoto(photoUrl)}
                                >
                                  <DeleteOutlineRoundedIcon fontSize="small" />
                                </IconButton>
                              </Tooltip>
                            </Stack>
                          </Box>
                        </Grid>
                      ))}
                    </Grid>
                  )}
                </Stack>
              )}
            </>
          )}
        </Box>
      </Box>
    </Drawer>
  );
}
