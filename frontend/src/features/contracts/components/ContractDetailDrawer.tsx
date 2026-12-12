import AddRoundedIcon from '@mui/icons-material/AddRounded';
import AssignmentTurnedInRoundedIcon from '@mui/icons-material/AssignmentTurnedInRounded';
import BadgeRoundedIcon from '@mui/icons-material/BadgeRounded';
import CheckCircleRoundedIcon from '@mui/icons-material/CheckCircleRounded';
import CloseRoundedIcon from '@mui/icons-material/CloseRounded';
import DeleteOutlineRoundedIcon from '@mui/icons-material/DeleteOutlineRounded';
import DrawRoundedIcon from '@mui/icons-material/DrawRounded';
import GavelRoundedIcon from '@mui/icons-material/GavelRounded';
import GroupRoundedIcon from '@mui/icons-material/GroupRounded';
import PictureAsPdfRoundedIcon from '@mui/icons-material/PictureAsPdfRounded';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Divider,
  Drawer,
  Grid2 as Grid,
  IconButton,
  MenuItem,
  Stack,
  Tab,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Tabs,
  TextField,
  Typography,
} from '@mui/material';
import { useEffect, useState, type ChangeEvent, type FormEvent } from 'react';
import { contractsApi } from '@/features/contracts/api/contracts.api';
import { SignaturePadDialog } from '@/features/contracts/components/SignaturePadDialog';
import { useCheckoutSettlementPreview } from '@/features/contracts/hooks/useCheckoutSettlementPreview';
import {
  useAddContractMemberMutation,
  useContractMembersQuery,
  useManageContractDetailQuery,
  useRemoveContractMemberMutation,
  useSignContractManageMutation,
  useTerminateContractMutation,
  useUpdateContractMemberMutation,
} from '@/features/contracts/hooks/useContracts';
import type {
  AssetDamageItemPayload,
  ContractMember,
  FinalUtilityItemPayload,
} from '@/features/contracts/types/contract.types';
import { useRoomAssetsQuery } from '@/features/rooms/hooks/useRooms';
import type { AssetCondition } from '@/features/rooms/types/room.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { ASSET_CONDITION_MAP, CONTRACT_STATUS_MAP } from '@/shared/constants/statusMaps';
import { compressImageFile } from '@/shared/utils/imageCompression';
import { formatDate, formatDateTime, formatVnd } from '@/shared/utils/format';

interface ContractDetailDrawerProps {
  contractId: string | null;
  onClose: () => void;
}

const DEFAULT_UTILITIES: FinalUtilityItemPayload[] = [
  { name: 'Tiền điện lẻ ngày', previousIndex: 0, finalIndex: 0, unitPrice: 3800, unitLabel: 'kWh' },
  { name: 'Tiền nước lẻ ngày', previousIndex: 0, finalIndex: 0, unitPrice: 18000, unitLabel: 'm³' },
];

export function ContractDetailDrawer({ contractId, onClose }: ContractDetailDrawerProps) {
  const [activeTab, setActiveTab] = useState(0);
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  // Signature state
  const [signSide, setSignSide] = useState<'LANDLORD' | 'TENANT' | null>(null);

  // Member add state
  const [showMemberForm, setShowMemberForm] = useState(false);
  const [memberName, setMemberName] = useState('');
  const [memberPhone, setMemberPhone] = useState('');
  const [memberIdentity, setMemberIdentity] = useState('');
  const [memberMoveIn, setMemberMoveIn] = useState(() => new Date().toISOString().slice(0, 10));
  const [uploadingMemberId, setUploadingMemberId] = useState<string | null>(null);

  // Termination state
  const [terminationReason, setTerminationReason] = useState('Hết hạn hợp đồng / Khách trả phòng');
  const [utilityItems, setUtilityItems] = useState<FinalUtilityItemPayload[]>(DEFAULT_UTILITIES);
  const [assetDamages, setAssetDamages] = useState<Record<string, AssetDamageItemPayload>>({});

  const { data: contract, isLoading } = useManageContractDetailQuery(contractId);
  const { data: members = [], isLoading: membersLoading } = useContractMembersQuery(contractId);
  const { data: roomAssets = [] } = useRoomAssetsQuery(contract?.roomId ?? null);

  const signMutation = useSignContractManageMutation();
  const addMemberMutation = useAddContractMemberMutation(contractId ?? '');
  const updateMemberMutation = useUpdateContractMemberMutation(contractId ?? '');
  const removeMemberMutation = useRemoveContractMemberMutation(contractId ?? '');
  const terminateMutation = useTerminateContractMutation();

  useEffect(() => {
    setFeedback(null);
    setActiveTab(0);
    setShowMemberForm(false);
    setUtilityItems(DEFAULT_UTILITIES);
    setAssetDamages({});
  }, [contractId]);

  const assetDamageList = Object.values(assetDamages).filter((item) => item.deductionAmount > 0);
  const settlementPreview = useCheckoutSettlementPreview(
    contract?.depositAmount ?? 0,
    utilityItems,
    assetDamageList,
  );

  const handleConfirmSign = async (signatureBase64: string) => {
    if (!contract || !signSide) return;
    setFeedback(null);
    try {
      const updated = await signMutation.mutateAsync({
        contractId: contract.id,
        payload: { signatureBase64, signerSide: signSide },
      });
      setSignSide(null);
      setFeedback({
        type: 'success',
        text: updated.hasContractPdf
          ? 'Hai bên đã ký đầy đủ! Đã xuất PDF hợp đồng và gửi email bản sao.'
          : `Đã lưu chữ ký ${signSide === 'LANDLORD' ? 'Chủ trọ' : 'Khách thuê'} kèm IP & dấu thời gian.`,
      });
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể lưu chữ ký') });
    }
  };

  const handleOpenPdf = async (type: 'CONTRACT' | 'TERMINATION') => {
    if (!contract) return;
    setFeedback(null);
    try {
      const doc = await contractsApi.getManagePdfUrl(contract.id, type);
      window.open(doc.url, '_blank', 'noopener,noreferrer');
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể mở file PDF') });
    }
  };

  const handleAddMember = async (event: FormEvent) => {
    event.preventDefault();
    if (!contract) return;
    setFeedback(null);
    try {
      await addMemberMutation.mutateAsync({
        fullName: memberName.trim(),
        phone: memberPhone.trim() || undefined,
        identityNumber: memberIdentity.trim() || undefined,
        moveInDate: memberMoveIn,
        isPrimaryTenant: false,
      });
      setMemberName('');
      setMemberPhone('');
      setMemberIdentity('');
      setShowMemberForm(false);
      setFeedback({ type: 'success', text: 'Đã thêm thành viên ở cùng' });
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể thêm thành viên') });
    }
  };

  const handleUploadIdCard = async (
    member: ContractMember,
    side: 'front' | 'back',
    event: ChangeEvent<HTMLInputElement>,
  ) => {
    const file = event.target.files?.[0];
    if (!file || !contract) return;
    setFeedback(null);
    setUploadingMemberId(`${member.id}-${side}`);
    try {
      const compressed = await compressImageFile(file, { maxWidthOrHeight: 1400, quality: 0.82 });
      const presigned = await contractsApi.presignIdCardUpload(contract.id, member.id, side, {
        fileName: compressed.name,
        contentType: compressed.type || 'image/jpeg',
      });
      const putRes = await fetch(presigned.uploadUrl, {
        method: 'PUT',
        headers: { 'Content-Type': compressed.type || 'image/jpeg' },
        body: compressed,
      });
      if (!putRes.ok) {
        throw new Error(`Tải ảnh CCCD lên MinIO thất bại (HTTP ${putRes.status})`);
      }
      await updateMemberMutation.mutateAsync({
        memberId: member.id,
        payload: {
          fullName: member.fullName,
          phone: member.phone ?? undefined,
          identityNumber: member.identityNumber ?? undefined,
          dateOfBirth: member.dateOfBirth ?? undefined,
          isPrimaryTenant: member.isPrimaryTenant,
          idCardFrontKey: side === 'front' ? presigned.objectKey : (member.idCardFrontKey ?? undefined),
          idCardBackKey: side === 'back' ? presigned.objectKey : (member.idCardBackKey ?? undefined),
          moveInDate: member.moveInDate,
          moveOutDate: member.moveOutDate ?? undefined,
          isActive: member.isActive,
        },
      });
      setFeedback({
        type: 'success',
        text: `Đã tải lên ảnh CCCD mặt ${side === 'front' ? 'trước' : 'sau'} cho ${member.fullName}`,
      });
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Tải ảnh CCCD thất bại') });
    } finally {
      setUploadingMemberId(null);
      event.target.value = '';
    }
  };

  const handleTerminate = async (event: FormEvent) => {
    event.preventDefault();
    if (!contract) return;
    setFeedback(null);
    if (settlementPreview.hasInvalidUtilityIndex) {
      setFeedback({ type: 'error', text: 'Chỉ số chốt cuối không được nhỏ hơn chỉ số cũ' });
      return;
    }

    try {
      await terminateMutation.mutateAsync({
        contractId: contract.id,
        payload: {
          terminationReason: terminationReason.trim(),
          utilityItems,
          assetDamages: assetDamageList,
        },
      });
      setFeedback({
        type: 'success',
        text: 'Đã thanh lý hợp đồng, giải phóng phòng về Trống và xuất biên bản thanh lý PDF!',
      });
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Thanh lý hợp đồng thất bại') });
    }
  };

  const statusMeta = contract ? CONTRACT_STATUS_MAP[contract.status] : null;
  const canSign = contract?.status === 'DRAFT' || contract?.status === 'PENDING_SIGNATURES';

  return (
    <>
      <Drawer
        anchor="right"
        open={Boolean(contractId)}
        onClose={onClose}
        PaperProps={{ sx: { width: { xs: '100%', sm: 640, md: 760 } } }}
      >
        <Box className="h-full flex flex-col">
          <Box className="px-5 py-4 flex items-center justify-between border-b border-slate-200 bg-white">
            <Box>
              <Stack direction="row" spacing={1} alignItems="center">
                <Typography variant="h6" fontWeight={700}>
                  {contract ? contract.contractCode : 'Chi tiết hợp đồng'}
                </Typography>
                {statusMeta && <Chip size="small" label={statusMeta.label} color={statusMeta.color} />}
              </Stack>
              {contract && (
                <Typography variant="caption" color="text.secondary">
                  {contract.buildingName} • Phòng {contract.roomNumber} • Khách: {contract.tenantFullName}
                </Typography>
              )}
            </Box>
            <IconButton onClick={onClose}>
              <CloseRoundedIcon />
            </IconButton>
          </Box>

          <Tabs
            value={activeTab}
            onChange={(_e, next) => setActiveTab(next)}
            variant="fullWidth"
            sx={{ borderBottom: 1, borderColor: 'divider', bgcolor: 'grey.50' }}
          >
            <Tab icon={<DrawRoundedIcon fontSize="small" />} iconPosition="start" label="Hợp đồng & Ký" />
            <Tab
              icon={<GroupRoundedIcon fontSize="small" />}
              iconPosition="start"
              label={`Thành viên (${members.length})`}
            />
            <Tab icon={<GavelRoundedIcon fontSize="small" />} iconPosition="start" label="Thanh lý & Hoàn cọc" />
          </Tabs>

          <Box className="flex-1 overflow-y-auto p-5">
            {feedback && (
              <Alert severity={feedback.type} onClose={() => setFeedback(null)} sx={{ mb: 2 }}>
                {feedback.text}
              </Alert>
            )}

            {isLoading || !contract ? (
              <Box className="py-12 flex justify-center">
                <CircularProgress />
              </Box>
            ) : (
              <>
                {/* TAB 0: CONTRACT INFO & SIGNATURES */}
                {activeTab === 0 && (
                  <Stack spacing={3}>
                    <Grid container spacing={1.5}>
                      <Grid size={{ xs: 6, sm: 3 }}>
                        <Box className="p-3 rounded-xl bg-slate-50 border border-slate-200">
                          <Typography variant="caption" color="text.secondary">
                            Giá thuê / tháng
                          </Typography>
                          <Typography variant="subtitle2" fontWeight={700} color="primary.main">
                            {formatVnd(contract.monthlyRent)}
                          </Typography>
                        </Box>
                      </Grid>
                      <Grid size={{ xs: 6, sm: 3 }}>
                        <Box className="p-3 rounded-xl bg-slate-50 border border-slate-200">
                          <Typography variant="caption" color="text.secondary">
                            Cọc hợp đồng
                          </Typography>
                          <Typography variant="subtitle2" fontWeight={700}>
                            {formatVnd(contract.depositAmount)}
                          </Typography>
                        </Box>
                      </Grid>
                      <Grid size={{ xs: 6, sm: 3 }}>
                        <Box className="p-3 rounded-xl bg-slate-50 border border-slate-200">
                          <Typography variant="caption" color="text.secondary">
                            Trừ cọc giữ chỗ
                          </Typography>
                          <Typography variant="subtitle2" fontWeight={700} color="success.main">
                            {formatVnd(contract.holdDepositDeducted)}
                          </Typography>
                        </Box>
                      </Grid>
                      <Grid size={{ xs: 6, sm: 3 }}>
                        <Box className="p-3 rounded-xl bg-slate-50 border border-slate-200">
                          <Typography variant="caption" color="text.secondary">
                            Cọc còn phải thu
                          </Typography>
                          <Typography variant="subtitle2" fontWeight={700} color="warning.main">
                            {formatVnd(contract.depositRemainingDue)}
                          </Typography>
                        </Box>
                      </Grid>
                    </Grid>

                    <Box className="p-4 rounded-xl border border-slate-200 bg-white">
                      <Typography variant="subtitle2" fontWeight={700} gutterBottom>
                        Thông tin hiệu lực
                      </Typography>
                      <Typography variant="body2">
                        Thời hạn: <strong>{formatDate(contract.startDate)}</strong> đến{' '}
                        <strong>{formatDate(contract.endDate)}</strong> • Ngày đóng tiền: ngày{' '}
                        <strong>{contract.paymentDay}</strong> hàng tháng
                      </Typography>
                      <Typography variant="body2" sx={{ mt: 0.5 }}>
                        Khách thuê: <strong>{contract.tenantFullName}</strong> ({contract.tenantPhone} •{' '}
                        {contract.tenantEmail})
                      </Typography>
                      {contract.termsNotes && (
                        <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
                          Ghi chú điều khoản: {contract.termsNotes}
                        </Typography>
                      )}
                    </Box>

                    {/* Signatures Panel */}
                    <Box className="p-4 rounded-xl border border-slate-200 bg-slate-50">
                      <Typography variant="subtitle2" fontWeight={700} sx={{ mb: 1.5 }}>
                        Chữ ký điện tử &amp; Dấu vết pháp lý (IP / Timestamp)
                      </Typography>

                      <Grid container spacing={2}>
                        <Grid size={{ xs: 12, sm: 6 }}>
                          <Box className="p-3.5 rounded-xl bg-white border border-slate-200 h-full flex flex-col justify-between">
                            <Box>
                              <Stack direction="row" justifyContent="space-between" alignItems="center">
                                <Typography variant="body2" fontWeight={700}>
                                  Bên A (Chủ trọ)
                                </Typography>
                                <Chip
                                  size="small"
                                  icon={contract.landlordSigned ? <CheckCircleRoundedIcon /> : undefined}
                                  label={contract.landlordSigned ? 'Đã ký' : 'Chưa ký'}
                                  color={contract.landlordSigned ? 'success' : 'warning'}
                                />
                              </Stack>
                              <Typography variant="caption" color="text.secondary" display="block" sx={{ mt: 0.75 }}>
                                {contract.landlordFullName}
                              </Typography>
                              {contract.landlordSigned && (
                                <Typography variant="caption" color="text.secondary" display="block" sx={{ mt: 0.5 }}>
                                  Lúc: {formatDateTime(contract.landlordSignedAt)}
                                  <br />
                                  IP: {contract.landlordSignedIp}
                                </Typography>
                              )}
                            </Box>
                            {canSign && (
                              <Button
                                size="small"
                                variant={contract.landlordSigned ? 'outlined' : 'contained'}
                                startIcon={<DrawRoundedIcon />}
                                sx={{ mt: 1.5 }}
                                onClick={() => setSignSide('LANDLORD')}
                              >
                                {contract.landlordSigned ? 'Ký lại (Chủ trọ)' : 'Ký ngay (Chủ trọ)'}
                              </Button>
                            )}
                          </Box>
                        </Grid>

                        <Grid size={{ xs: 12, sm: 6 }}>
                          <Box className="p-3.5 rounded-xl bg-white border border-slate-200 h-full flex flex-col justify-between">
                            <Box>
                              <Stack direction="row" justifyContent="space-between" alignItems="center">
                                <Typography variant="body2" fontWeight={700}>
                                  Bên B (Khách thuê)
                                </Typography>
                                <Chip
                                  size="small"
                                  icon={contract.tenantSigned ? <CheckCircleRoundedIcon /> : undefined}
                                  label={contract.tenantSigned ? 'Đã ký' : 'Chưa ký'}
                                  color={contract.tenantSigned ? 'success' : 'warning'}
                                />
                              </Stack>
                              <Typography variant="caption" color="text.secondary" display="block" sx={{ mt: 0.75 }}>
                                {contract.tenantFullName}
                              </Typography>
                              {contract.tenantSigned && (
                                <Typography variant="caption" color="text.secondary" display="block" sx={{ mt: 0.5 }}>
                                  Lúc: {formatDateTime(contract.tenantSignedAt)}
                                  <br />
                                  IP: {contract.tenantSignedIp}
                                </Typography>
                              )}
                            </Box>
                            {canSign && (
                              <Button
                                size="small"
                                variant={contract.tenantSigned ? 'outlined' : 'contained'}
                                color="secondary"
                                startIcon={<DrawRoundedIcon />}
                                sx={{ mt: 1.5 }}
                                onClick={() => setSignSide('TENANT')}
                              >
                                {contract.tenantSigned ? 'Ký lại tại chỗ' : 'Khách ký trực tiếp'}
                              </Button>
                            )}
                          </Box>
                        </Grid>
                      </Grid>

                      <Stack direction="row" spacing={1.5} sx={{ mt: 2 }} flexWrap="wrap">
                        {contract.hasContractPdf && (
                          <Button
                            variant="contained"
                            color="success"
                            startIcon={<PictureAsPdfRoundedIcon />}
                            onClick={() => handleOpenPdf('CONTRACT')}
                          >
                            Tải PDF Hợp đồng đã ký
                          </Button>
                        )}
                        {contract.hasTerminationPdf && (
                          <Button
                            variant="outlined"
                            color="warning"
                            startIcon={<PictureAsPdfRoundedIcon />}
                            onClick={() => handleOpenPdf('TERMINATION')}
                          >
                            Tải Biên bản thanh lý PDF
                          </Button>
                        )}
                      </Stack>
                    </Box>
                  </Stack>
                )}

                {/* TAB 1: MEMBERS & ID CARDS */}
                {activeTab === 1 && (
                  <Stack spacing={2.5}>
                    <Stack direction="row" justifyContent="space-between" alignItems="center">
                      <Typography variant="subtitle2" fontWeight={700}>
                        Danh sách thành viên lưu trú &amp; Ảnh CCCD (MinIO)
                      </Typography>
                      {!showMemberForm && (
                        <Button
                          size="small"
                          variant="contained"
                          startIcon={<AddRoundedIcon />}
                          onClick={() => setShowMemberForm(true)}
                        >
                          Thêm người ở cùng
                        </Button>
                      )}
                    </Stack>

                    {showMemberForm && (
                      <Box
                        component="form"
                        onSubmit={handleAddMember}
                        className="p-4 rounded-xl bg-slate-50 border border-slate-200"
                      >
                        <Grid container spacing={1.5}>
                          <Grid size={{ xs: 12, sm: 6 }}>
                            <TextField
                              label="Họ và tên"
                              size="small"
                              value={memberName}
                              onChange={(e) => setMemberName(e.target.value)}
                              required
                              fullWidth
                            />
                          </Grid>
                          <Grid size={{ xs: 12, sm: 6 }}>
                            <TextField
                              label="Số điện thoại"
                              size="small"
                              value={memberPhone}
                              onChange={(e) => setMemberPhone(e.target.value)}
                              fullWidth
                            />
                          </Grid>
                          <Grid size={{ xs: 12, sm: 6 }}>
                            <TextField
                              label="Số CCCD / CMND"
                              size="small"
                              value={memberIdentity}
                              onChange={(e) => setMemberIdentity(e.target.value)}
                              fullWidth
                            />
                          </Grid>
                          <Grid size={{ xs: 12, sm: 6 }}>
                            <TextField
                              label="Ngày dọn vào"
                              type="date"
                              size="small"
                              slotProps={{ inputLabel: { shrink: true } }}
                              value={memberMoveIn}
                              onChange={(e) => setMemberMoveIn(e.target.value)}
                              required
                              fullWidth
                            />
                          </Grid>
                        </Grid>
                        <Stack direction="row" spacing={1} justifyContent="flex-end" sx={{ mt: 2 }}>
                          <Button size="small" onClick={() => setShowMemberForm(false)}>
                            Hủy
                          </Button>
                          <Button
                            type="submit"
                            size="small"
                            variant="contained"
                            disabled={addMemberMutation.isPending}
                          >
                            Lưu thành viên
                          </Button>
                        </Stack>
                      </Box>
                    )}

                    {membersLoading ? (
                      <Box className="py-8 flex justify-center">
                        <CircularProgress size={24} />
                      </Box>
                    ) : (
                      <Stack spacing={2}>
                        {members.map((member) => (
                          <Box
                            key={member.id}
                            className="p-4 rounded-xl border border-slate-200 bg-white"
                          >
                            <Stack direction="row" justifyContent="space-between" alignItems="flex-start">
                              <Box>
                                <Stack direction="row" spacing={1} alignItems="center">
                                  <Typography variant="subtitle2" fontWeight={700}>
                                    {member.fullName}
                                  </Typography>
                                  {member.isPrimaryTenant && (
                                    <Chip size="small" label="Khách thuê chính" color="primary" />
                                  )}
                                </Stack>
                                <Typography variant="caption" color="text.secondary" display="block">
                                  SĐT: {member.phone ?? '—'} • CCCD: {member.identityNumber ?? '—'} • Vào ngày{' '}
                                  {formatDate(member.moveInDate)}
                                </Typography>
                              </Box>
                              {!member.isPrimaryTenant && (
                                <IconButton
                                  size="small"
                                  color="error"
                                  onClick={() => removeMemberMutation.mutate(member.id)}
                                >
                                  <DeleteOutlineRoundedIcon fontSize="small" />
                                </IconButton>
                              )}
                            </Stack>

                            <Divider sx={{ my: 1.5 }} />

                            <Grid container spacing={1.5}>
                              {(['front', 'back'] as const).map((side) => {
                                const url = side === 'front' ? member.idCardFrontUrl : member.idCardBackUrl;
                                const isBusy = uploadingMemberId === `${member.id}-${side}`;
                                return (
                                  <Grid size={{ xs: 12, sm: 6 }} key={side}>
                                    <Box className="p-2.5 rounded-lg bg-slate-50 border border-slate-200">
                                      <Stack
                                        direction="row"
                                        justifyContent="space-between"
                                        alignItems="center"
                                        sx={{ mb: 1 }}
                                      >
                                        <Stack direction="row" spacing={0.5} alignItems="center">
                                          <BadgeRoundedIcon sx={{ fontSize: 16, color: 'text.secondary' }} />
                                          <Typography variant="caption" fontWeight={600}>
                                            CCCD mặt {side === 'front' ? 'trước' : 'sau'}
                                          </Typography>
                                        </Stack>
                                        <Button
                                          component="label"
                                          size="small"
                                          disabled={isBusy}
                                        >
                                          {isBusy ? 'Đang tải...' : url ? 'Đổi ảnh' : 'Tải lên'}
                                          <input
                                            type="file"
                                            hidden
                                            accept="image/jpeg,image/png,image/webp"
                                            onChange={(e) => handleUploadIdCard(member, side, e)}
                                          />
                                        </Button>
                                      </Stack>
                                      {url ? (
                                        <Box
                                          component="img"
                                          src={url}
                                          alt={`CCCD ${side}`}
                                          sx={{
                                            width: '100%',
                                            height: 110,
                                            objectFit: 'cover',
                                            borderRadius: 1.5,
                                          }}
                                        />
                                      ) : (
                                        <Typography variant="caption" color="text.disabled">
                                          Chưa tải ảnh CCCD
                                        </Typography>
                                      )}
                                    </Box>
                                  </Grid>
                                );
                              })}
                            </Grid>
                          </Box>
                        ))}
                      </Stack>
                    )}
                  </Stack>
                )}

                {/* TAB 2: CHECKOUT & TERMINATION */}
                {activeTab === 2 && (
                  <Stack spacing={2.5}>
                    {contract.status === 'TERMINATED' ? (
                      <Box className="p-4 rounded-xl bg-amber-50 border border-amber-200">
                        <Stack direction="row" spacing={1} alignItems="center" sx={{ mb: 1 }}>
                          <AssignmentTurnedInRoundedIcon color="warning" />
                          <Typography variant="subtitle1" fontWeight={700}>
                            Hợp đồng đã được thanh lý lúc {formatDateTime(contract.terminatedAt)}
                          </Typography>
                        </Stack>
                        <Typography variant="body2" gutterBottom>
                          Lý do: {contract.terminationReason}
                        </Typography>
                        <Divider sx={{ my: 1.5 }} />
                        <Typography variant="body2">
                          Tiền cọc ban đầu: <strong>{formatVnd(contract.depositAmount)}</strong>
                        </Typography>
                        <Typography variant="body2">
                          Khấu trừ điện/nước lẻ ngày:{' '}
                          <strong>- {formatVnd(contract.finalUtilityDeduction)}</strong>
                        </Typography>
                        <Typography variant="body2">
                          Khấu trừ hư hỏng tài sản:{' '}
                          <strong>- {formatVnd(contract.assetDamageDeduction)}</strong>
                        </Typography>
                        <Typography variant="subtitle1" fontWeight={800} color="primary.main" sx={{ mt: 1 }}>
                          Số tiền hoàn trả khách: {formatVnd(contract.depositRefundAmount)}
                        </Typography>
                        {contract.hasTerminationPdf && (
                          <Button
                            variant="contained"
                            color="warning"
                            startIcon={<PictureAsPdfRoundedIcon />}
                            sx={{ mt: 2 }}
                            onClick={() => handleOpenPdf('TERMINATION')}
                          >
                            Tải Biên bản thanh lý PDF
                          </Button>
                        )}
                      </Box>
                    ) : contract.status !== 'ACTIVE' ? (
                      <Alert severity="info">
                        Chỉ hợp đồng ở trạng thái <strong>Đang hiệu lực</strong> mới có thể thực hiện
                        thanh lý và quyết toán hoàn cọc.
                      </Alert>
                    ) : (
                      <Box component="form" onSubmit={handleTerminate}>
                        <Stack spacing={2.5}>
                          <TextField
                            label="Lý do thanh lý hợp đồng"
                            size="small"
                            value={terminationReason}
                            onChange={(e) => setTerminationReason(e.target.value)}
                            required
                            fullWidth
                          />

                          {/* Final utility readings */}
                          <Box className="p-3.5 rounded-xl border border-slate-200 bg-slate-50">
                            <Typography variant="subtitle2" fontWeight={700} sx={{ mb: 1.5 }}>
                              1. Chốt chỉ số điện nước lẻ ngày
                            </Typography>
                            <Stack spacing={1.5}>
                              {utilityItems.map((item, idx) => (
                                <Grid container spacing={1.25} key={item.name} alignItems="center">
                                  <Grid size={{ xs: 12, sm: 3.5 }}>
                                    <Typography variant="body2" fontWeight={600}>
                                      {item.name}
                                    </Typography>
                                  </Grid>
                                  <Grid size={{ xs: 4, sm: 2.5 }}>
                                    <TextField
                                      label="Số cũ"
                                      type="number"
                                      size="small"
                                      value={item.previousIndex}
                                      onChange={(e) =>
                                        setUtilityItems((prev) =>
                                          prev.map((u, i) =>
                                            i === idx ? { ...u, previousIndex: Number(e.target.value) } : u,
                                          ),
                                        )
                                      }
                                      fullWidth
                                    />
                                  </Grid>
                                  <Grid size={{ xs: 4, sm: 2.5 }}>
                                    <TextField
                                      label="Số chốt cuối"
                                      type="number"
                                      size="small"
                                      value={item.finalIndex}
                                      onChange={(e) =>
                                        setUtilityItems((prev) =>
                                          prev.map((u, i) =>
                                            i === idx ? { ...u, finalIndex: Number(e.target.value) } : u,
                                          ),
                                        )
                                      }
                                      fullWidth
                                    />
                                  </Grid>
                                  <Grid size={{ xs: 4, sm: 3.5 }}>
                                    <TextField
                                      label={`Đơn giá (${item.unitLabel ?? ''})`}
                                      type="number"
                                      size="small"
                                      value={item.unitPrice}
                                      onChange={(e) =>
                                        setUtilityItems((prev) =>
                                          prev.map((u, i) =>
                                            i === idx ? { ...u, unitPrice: Number(e.target.value) } : u,
                                          ),
                                        )
                                      }
                                      fullWidth
                                    />
                                  </Grid>
                                </Grid>
                              ))}
                            </Stack>
                          </Box>

                          {/* Handover asset inspection */}
                          <Box className="p-3.5 rounded-xl border border-slate-200 bg-slate-50">
                            <Typography variant="subtitle2" fontWeight={700} sx={{ mb: 1.5 }}>
                              2. Đối chiếu tài sản phòng (khấu trừ nếu hư hỏng / thất lạc)
                            </Typography>
                            {roomAssets.length === 0 ? (
                              <Typography variant="caption" color="text.secondary">
                                Phòng này không có danh mục tài sản bàn giao.
                              </Typography>
                            ) : (
                              <TableContainer className="bg-white rounded-lg border border-slate-200">
                                <Table size="small">
                                  <TableHead>
                                    <TableRow>
                                      <TableCell>Tài sản</TableCell>
                                      <TableCell>Tình trạng trả phòng</TableCell>
                                      <TableCell align="right">Khấu trừ (VNĐ)</TableCell>
                                    </TableRow>
                                  </TableHead>
                                  <TableBody>
                                    {roomAssets.map((asset) => {
                                      const current = assetDamages[asset.id] ?? {
                                        assetId: asset.id,
                                        newCondition: asset.condition,
                                        deductionAmount: 0,
                                        note: '',
                                      };
                                      return (
                                        <TableRow key={asset.id}>
                                          <TableCell>
                                            <Typography variant="body2" fontWeight={600}>
                                              {asset.name} (x{asset.quantity})
                                            </Typography>
                                            <Typography variant="caption" color="text.secondary">
                                              Đền bù chuẩn: {formatVnd(asset.compensationValue)}
                                            </Typography>
                                          </TableCell>
                                          <TableCell>
                                            <TextField
                                              select
                                              size="small"
                                              value={current.newCondition}
                                              onChange={(e) => {
                                                const nextCond = e.target.value as AssetCondition;
                                                const suggestedDeduction =
                                                  nextCond === 'DAMAGED' || nextCond === 'MISSING'
                                                    ? asset.compensationValue
                                                    : 0;
                                                setAssetDamages((prev) => ({
                                                  ...prev,
                                                  [asset.id]: {
                                                    ...current,
                                                    newCondition: nextCond,
                                                    deductionAmount: suggestedDeduction,
                                                  },
                                                }));
                                              }}
                                              sx={{ minWidth: 130 }}
                                            >
                                              {Object.entries(ASSET_CONDITION_MAP).map(([k, meta]) => (
                                                <MenuItem key={k} value={k}>
                                                  {meta.label}
                                                </MenuItem>
                                              ))}
                                            </TextField>
                                          </TableCell>
                                          <TableCell align="right">
                                            <TextField
                                              type="number"
                                              size="small"
                                              slotProps={{ htmlInput: { min: 0, step: 50000 } }}
                                              value={current.deductionAmount}
                                              onChange={(e) =>
                                                setAssetDamages((prev) => ({
                                                  ...prev,
                                                  [asset.id]: {
                                                    ...current,
                                                    deductionAmount: Number(e.target.value) || 0,
                                                  },
                                                }))
                                              }
                                              sx={{ width: 130 }}
                                            />
                                          </TableCell>
                                        </TableRow>
                                      );
                                    })}
                                  </TableBody>
                                </Table>
                              </TableContainer>
                            )}
                          </Box>

                          {/* Live Settlement Summary */}
                          <Box className="p-4 rounded-xl bg-emerald-50 border border-emerald-200">
                            <Typography variant="subtitle2" fontWeight={700} gutterBottom>
                              3. Tạm tính Quyết toán hoàn cọc
                            </Typography>
                            <Stack spacing={0.5}>
                              <Stack direction="row" justifyContent="space-between">
                                <Typography variant="body2">Tiền cọc hợp đồng (A):</Typography>
                                <Typography variant="body2" fontWeight={700}>
                                  {formatVnd(settlementPreview.depositAmount)}
                                </Typography>
                              </Stack>
                              <Stack direction="row" justifyContent="space-between">
                                <Typography variant="body2">Khấu trừ điện/nước lẻ ngày (B):</Typography>
                                <Typography variant="body2" color="error.main">
                                  - {formatVnd(settlementPreview.finalUtilityDeduction)}
                                </Typography>
                              </Stack>
                              <Stack direction="row" justifyContent="space-between">
                                <Typography variant="body2">Khấu trừ hư hỏng tài sản (C):</Typography>
                                <Typography variant="body2" color="error.main">
                                  - {formatVnd(settlementPreview.assetDamageDeduction)}
                                </Typography>
                              </Stack>
                              <Divider sx={{ my: 1 }} />
                              <Stack direction="row" justifyContent="space-between">
                                <Typography variant="subtitle1" fontWeight={800}>
                                  Hoàn trả cho khách (A - B - C):
                                </Typography>
                                <Typography
                                  variant="subtitle1"
                                  fontWeight={800}
                                  color={
                                    settlementPreview.depositRefundAmount >= 0
                                      ? 'success.main'
                                      : 'error.main'
                                  }
                                >
                                  {formatVnd(settlementPreview.depositRefundAmount)}
                                </Typography>
                              </Stack>
                            </Stack>
                          </Box>

                          <Button
                            type="submit"
                            variant="contained"
                            color="warning"
                            size="large"
                            disabled={terminateMutation.isPending || settlementPreview.hasInvalidUtilityIndex}
                          >
                            {terminateMutation.isPending
                              ? 'Đang thanh lý & xuất PDF...'
                              : 'Xác nhận Thanh lý hợp đồng & Xuất biên bản PDF'}
                          </Button>
                        </Stack>
                      </Box>
                    )}
                  </Stack>
                )}
              </>
            )}
          </Box>
        </Box>
      </Drawer>

      <SignaturePadDialog
        open={Boolean(signSide)}
        title={signSide === 'LANDLORD' ? 'Chữ ký điện tử Chủ trọ (Bên A)' : 'Chữ ký điện tử Khách thuê (Bên B)'}
        subtitle={contract ? `${contract.contractCode} • Phòng ${contract.roomNumber}` : undefined}
        isSubmitting={signMutation.isPending}
        onClose={() => setSignSide(null)}
        onConfirm={handleConfirmSign}
      />
    </>
  );
}
