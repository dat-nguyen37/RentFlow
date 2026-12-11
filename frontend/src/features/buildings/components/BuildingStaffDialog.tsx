import DeleteOutlineRoundedIcon from '@mui/icons-material/DeleteOutlineRounded';
import PersonAddAlt1RoundedIcon from '@mui/icons-material/PersonAddAlt1Rounded';
import SupervisorAccountRoundedIcon from '@mui/icons-material/SupervisorAccountRounded';
import {
  Alert,
  Avatar,
  Box,
  Button,
  Chip,
  CircularProgress,
  Collapse,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  FormControlLabel,
  Grid2 as Grid,
  IconButton,
  List,
  ListItem,
  ListItemAvatar,
  ListItemText,
  Stack,
  Switch,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import { useState, type FormEvent } from 'react';
import {
  useAssignBuildingStaffMutation,
  useBuildingStaffQuery,
  useRemoveBuildingStaffMutation,
} from '@/features/buildings/hooks/useBuildings';
import type { Building } from '@/features/buildings/types/building.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { formatDate } from '@/shared/utils/format';

interface BuildingStaffDialogProps {
  building: Building | null;
  isOwner: boolean;
  onClose: () => void;
}

export function BuildingStaffDialog({ building, isOwner, onClose }: BuildingStaffDialogProps) {
  const [email, setEmail] = useState('');
  const [createNewAccount, setCreateNewAccount] = useState(false);
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  const buildingId = building?.id ?? '';
  const { data: staffList = [], isLoading } = useBuildingStaffQuery(building?.id ?? null);
  const assignMutation = useAssignBuildingStaffMutation(buildingId);
  const removeMutation = useRemoveBuildingStaffMutation(buildingId);

  const resetForm = () => {
    setEmail('');
    setFullName('');
    setPhone('');
    setPassword('');
    setCreateNewAccount(false);
  };

  const handleAssign = async (event: FormEvent) => {
    event.preventDefault();
    if (!building) return;
    setErrorMessage(null);
    setSuccessMessage(null);

    try {
      await assignMutation.mutateAsync({
        email: email.trim(),
        fullName: createNewAccount ? fullName.trim() : undefined,
        phone: createNewAccount ? phone.trim() : undefined,
        password: createNewAccount ? password : undefined,
      });
      setSuccessMessage('Đã phân công quản lý cho khu trọ thành công');
      resetForm();
    } catch (err) {
      setErrorMessage(extractApiErrorMessage(err, 'Không thể phân công quản lý'));
    }
  };

  const handleRemove = async (staffId: string, staffName: string) => {
    setErrorMessage(null);
    setSuccessMessage(null);
    try {
      await removeMutation.mutateAsync(staffId);
      setSuccessMessage(`Đã gỡ quyền quản lý của ${staffName}`);
    } catch (err) {
      setErrorMessage(extractApiErrorMessage(err, 'Không thể gỡ quản lý'));
    }
  };

  return (
    <Dialog open={Boolean(building)} onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle>
        <Stack direction="row" spacing={1.25} alignItems="center">
          <SupervisorAccountRoundedIcon color="primary" />
          <Box>
            <Typography variant="h6" fontWeight={700} lineHeight={1.2}>
              Quản lý khu trọ
            </Typography>
            <Typography variant="caption" color="text.secondary">
              {building?.name} ({building?.code})
            </Typography>
          </Box>
        </Stack>
      </DialogTitle>

      <DialogContent dividers>
        <Stack spacing={2.5}>
          {errorMessage && <Alert severity="error">{errorMessage}</Alert>}
          {successMessage && <Alert severity="success">{successMessage}</Alert>}

          {isOwner && (
            <Box
              component="form"
              onSubmit={handleAssign}
              className="p-4 rounded-xl bg-slate-50 border border-slate-200"
            >
              <Typography variant="subtitle2" fontWeight={700} gutterBottom>
                Phân công Quản lý khu (MANAGER)
              </Typography>
              <Typography variant="caption" color="text.secondary" display="block" sx={{ mb: 2 }}>
                Nhập email tài khoản MANAGER đã có, hoặc bật tùy chọn tạo tài khoản mới và gán trực tiếp.
              </Typography>

              <Stack spacing={1.75}>
                <TextField
                  label="Email quản lý"
                  type="email"
                  size="small"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                  fullWidth
                />

                <FormControlLabel
                  control={
                    <Switch
                      size="small"
                      checked={createNewAccount}
                      onChange={(e) => setCreateNewAccount(e.target.checked)}
                    />
                  }
                  label={
                    <Typography variant="body2">
                      Tạo tài khoản Quản lý mới (nếu email chưa tồn tại)
                    </Typography>
                  }
                />

                <Collapse in={createNewAccount}>
                  <Grid container spacing={1.5}>
                    <Grid size={{ xs: 12, sm: 6 }}>
                      <TextField
                        label="Họ và tên"
                        size="small"
                        value={fullName}
                        onChange={(e) => setFullName(e.target.value)}
                        required={createNewAccount}
                        fullWidth
                      />
                    </Grid>
                    <Grid size={{ xs: 12, sm: 6 }}>
                      <TextField
                        label="Số điện thoại"
                        size="small"
                        placeholder="09xxxxxxxx"
                        value={phone}
                        onChange={(e) => setPhone(e.target.value)}
                        required={createNewAccount}
                        fullWidth
                      />
                    </Grid>
                    <Grid size={{ xs: 12 }}>
                      <TextField
                        label="Mật khẩu tạm (tối thiểu 8 ký tự)"
                        type="password"
                        size="small"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        required={createNewAccount}
                        fullWidth
                      />
                    </Grid>
                  </Grid>
                </Collapse>

                <Box>
                  <Button
                    type="submit"
                    variant="contained"
                    size="small"
                    startIcon={<PersonAddAlt1RoundedIcon />}
                    disabled={assignMutation.isPending}
                  >
                    {assignMutation.isPending ? 'Đang phân công...' : 'Phân công quản lý'}
                  </Button>
                </Box>
              </Stack>
            </Box>
          )}

          <Divider />

          <Box>
            <Typography variant="subtitle2" fontWeight={700} sx={{ mb: 1 }}>
              Nhân sự đang quản lý ({staffList.length})
            </Typography>

            {isLoading ? (
              <Box className="py-6 flex justify-center">
                <CircularProgress size={24} />
              </Box>
            ) : staffList.length === 0 ? (
              <Typography variant="body2" color="text.secondary" className="py-4 text-center">
                Chưa có Quản lý nào được phân công cho khu trọ này.
              </Typography>
            ) : (
              <List disablePadding>
                {staffList.map((staff) => (
                  <ListItem
                    key={staff.id}
                    divider
                    sx={{ px: 0 }}
                    secondaryAction={
                      isOwner ? (
                        <Tooltip title="Gỡ quyền quản lý">
                          <IconButton
                            edge="end"
                            color="error"
                            size="small"
                            disabled={removeMutation.isPending}
                            onClick={() => handleRemove(staff.id, staff.fullName)}
                          >
                            <DeleteOutlineRoundedIcon fontSize="small" />
                          </IconButton>
                        </Tooltip>
                      ) : null
                    }
                  >
                    <ListItemAvatar>
                      <Avatar sx={{ bgcolor: 'primary.main', width: 36, height: 36, fontSize: 14 }}>
                        {staff.fullName.charAt(0).toUpperCase()}
                      </Avatar>
                    </ListItemAvatar>
                    <ListItemText
                      primary={
                        <Stack direction="row" spacing={1} alignItems="center">
                          <Typography variant="body2" fontWeight={600}>
                            {staff.fullName}
                          </Typography>
                          <Chip label="Quản lý khu" size="small" color="info" variant="outlined" />
                        </Stack>
                      }
                      secondary={`${staff.email} • ${staff.phone} • Gán ngày ${formatDate(staff.createdAt)}`}
                    />
                  </ListItem>
                ))}
              </List>
            )}
          </Box>
        </Stack>
      </DialogContent>

      <DialogActions sx={{ px: 3, py: 1.5 }}>
        <Button onClick={onClose}>Đóng</Button>
      </DialogActions>
    </Dialog>
  );
}
