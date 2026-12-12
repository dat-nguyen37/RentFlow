import CheckCircleRoundedIcon from '@mui/icons-material/CheckCircleRounded';
import DescriptionRoundedIcon from '@mui/icons-material/DescriptionRounded';
import DrawRoundedIcon from '@mui/icons-material/DrawRounded';
import PictureAsPdfRoundedIcon from '@mui/icons-material/PictureAsPdfRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Divider,
  Stack,
  Typography,
} from '@mui/material';
import { useState } from 'react';
import { contractsApi } from '@/features/contracts/api/contracts.api';
import { SignaturePadDialog } from '@/features/contracts/components/SignaturePadDialog';
import {
  useSignContractTenantMutation,
  useTenantContractsQuery,
} from '@/features/contracts/hooks/useContracts';
import type { Contract } from '@/features/contracts/types/contract.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { CONTRACT_STATUS_MAP } from '@/shared/constants/statusMaps';
import { formatDate, formatDateTime, formatVnd } from '@/shared/utils/format';

export function TenantContractsPage() {
  const { data: contracts = [], isLoading, error } = useTenantContractsQuery();
  const signMutation = useSignContractTenantMutation();

  const [signingContract, setSigningContract] = useState<Contract | null>(null);
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const handleConfirmSign = async (signatureBase64: string) => {
    if (!signingContract) return;
    setFeedback(null);
    try {
      const updated = await signMutation.mutateAsync({
        contractId: signingContract.id,
        signatureBase64,
      });
      setSigningContract(null);
      setFeedback({
        type: 'success',
        text: updated.hasContractPdf
          ? 'Ký hợp đồng hoàn tất! Bản sao PDF đã được gửi về email của bạn.'
          : 'Đã lưu chữ ký của bạn, đang chờ Chủ trọ ký xác nhận.',
      });
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể ký hợp đồng') });
    }
  };

  const handleOpenPdf = async (contractId: string, type: 'CONTRACT' | 'TERMINATION') => {
    setFeedback(null);
    try {
      const doc = await contractsApi.getTenantPdfUrl(contractId, type);
      window.open(doc.url, '_blank', 'noopener,noreferrer');
    } catch (err) {
      setFeedback({ type: 'error', text: extractApiErrorMessage(err, 'Không thể tải file PDF') });
    }
  };

  return (
    <Stack spacing={2.5}>
      <Box>
        <Typography variant="h6" fontWeight={700}>
          Hợp đồng thuê phòng của tôi
        </Typography>
        <Typography variant="body2" color="text.secondary">
          Xem điều khoản, ký tay điện tử trực tiếp trên điện thoại và tải bản sao PDF bất cứ lúc nào.
        </Typography>
      </Box>

      {feedback && (
        <Alert severity={feedback.type} onClose={() => setFeedback(null)}>
          {feedback.text}
        </Alert>
      )}
      {error && (
        <Alert severity="error">
          {extractApiErrorMessage(error, 'Không thể tải danh sách hợp đồng')}
        </Alert>
      )}

      {isLoading ? (
        <Box className="py-12 flex justify-center">
          <CircularProgress />
        </Box>
      ) : contracts.length === 0 ? (
        <Card variant="outlined" sx={{ borderRadius: 3, p: 4, textAlign: 'center' }}>
          <DescriptionRoundedIcon sx={{ fontSize: 44, color: 'text.disabled', mb: 1 }} />
          <Typography variant="subtitle1" fontWeight={700}>
            Chưa có hợp đồng nào
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Khi Chủ trọ lập hợp đồng cho bạn, hợp đồng sẽ hiển thị tại đây để bạn xem và ký điện tử.
          </Typography>
        </Card>
      ) : (
        <Stack spacing={2}>
          {contracts.map((contract) => {
            const meta = CONTRACT_STATUS_MAP[contract.status];
            const needsTenantSign =
              (contract.status === 'PENDING_SIGNATURES' || contract.status === 'DRAFT') &&
              !contract.tenantSigned;

            return (
              <Card key={contract.id} variant="outlined" sx={{ borderRadius: 3 }}>
                <CardContent>
                  <Stack direction="row" justifyContent="space-between" alignItems="flex-start" spacing={1}>
                    <Box>
                      <Typography variant="subtitle1" fontWeight={700}>
                        {contract.contractCode} — Phòng {contract.roomNumber}
                      </Typography>
                      <Typography variant="caption" color="text.secondary">
                        {contract.buildingName} • {contract.buildingAddress}
                      </Typography>
                    </Box>
                    <Chip size="small" label={meta?.label ?? contract.status} color={meta?.color ?? 'default'} />
                  </Stack>

                  <Divider sx={{ my: 1.5 }} />

                  <Stack spacing={0.75}>
                    <Typography variant="body2">
                      Giá thuê: <strong>{formatVnd(contract.monthlyRent)}/tháng</strong> (đóng ngày{' '}
                      {contract.paymentDay})
                    </Typography>
                    <Typography variant="body2">
                      Thời hạn: <strong>{formatDate(contract.startDate)}</strong> →{' '}
                      <strong>{formatDate(contract.endDate)}</strong>
                    </Typography>
                    <Typography variant="body2">
                      Tiền cọc: <strong>{formatVnd(contract.depositAmount)}</strong>
                      {contract.holdDepositDeducted > 0 &&
                        ` (đã trừ cọc giữ chỗ ${formatVnd(contract.holdDepositDeducted)})`}
                    </Typography>
                    <Stack direction="row" spacing={1} sx={{ pt: 0.5 }} flexWrap="wrap">
                      <Chip
                        size="small"
                        icon={contract.landlordSigned ? <CheckCircleRoundedIcon /> : undefined}
                        color={contract.landlordSigned ? 'success' : 'default'}
                        label={contract.landlordSigned ? 'Chủ trọ đã ký' : 'Chờ Chủ trọ ký'}
                      />
                      <Chip
                        size="small"
                        icon={contract.tenantSigned ? <CheckCircleRoundedIcon /> : undefined}
                        color={contract.tenantSigned ? 'success' : 'warning'}
                        label={
                          contract.tenantSigned
                            ? `Bạn đã ký (${formatDateTime(contract.tenantSignedAt)})`
                            : 'Bạn chưa ký'
                        }
                      />
                    </Stack>
                  </Stack>

                  <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.25} sx={{ mt: 2 }}>
                    {needsTenantSign && (
                      <Button
                        variant="contained"
                        startIcon={<DrawRoundedIcon />}
                        onClick={() => setSigningContract(contract)}
                      >
                        Ký hợp đồng ngay
                      </Button>
                    )}
                    {contract.hasContractPdf && (
                      <Button
                        variant="outlined"
                        startIcon={<PictureAsPdfRoundedIcon />}
                        onClick={() => handleOpenPdf(contract.id, 'CONTRACT')}
                      >
                        Tải PDF Hợp đồng
                      </Button>
                    )}
                    {contract.hasTerminationPdf && (
                      <Button
                        variant="outlined"
                        color="warning"
                        startIcon={<PictureAsPdfRoundedIcon />}
                        onClick={() => handleOpenPdf(contract.id, 'TERMINATION')}
                      >
                        Tải Biên bản thanh lý
                      </Button>
                    )}
                  </Stack>
                </CardContent>
              </Card>
            );
          })}
        </Stack>
      )}

      <SignaturePadDialog
        open={Boolean(signingContract)}
        title="Ký xác nhận Hợp đồng thuê phòng"
        subtitle={
          signingContract
            ? `${signingContract.contractCode} • Phòng ${signingContract.roomNumber}`
            : undefined
        }
        isSubmitting={signMutation.isPending}
        onClose={() => setSigningContract(null)}
        onConfirm={handleConfirmSign}
      />
    </Stack>
  );
}
