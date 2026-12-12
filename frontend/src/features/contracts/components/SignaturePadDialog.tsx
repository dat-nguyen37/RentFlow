import ClearRoundedIcon from '@mui/icons-material/ClearRounded';
import DrawRoundedIcon from '@mui/icons-material/DrawRounded';
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Stack,
  Typography,
} from '@mui/material';
import { useState } from 'react';
import SignatureCanvas from 'react-signature-canvas';
import { useSignatureCanvas } from '@/features/contracts/hooks/useSignatureCanvas';

interface SignaturePadDialogProps {
  open: boolean;
  title: string;
  subtitle?: string;
  isSubmitting: boolean;
  errorMessage?: string | null;
  onClose: () => void;
  onConfirm: (signatureBase64: string) => Promise<void> | void;
}

export function SignaturePadDialog({
  open,
  title,
  subtitle,
  isSubmitting,
  errorMessage,
  onClose,
  onConfirm,
}: SignaturePadDialogProps) {
  const { canvasRef, hasStroke, handleEndStroke, clear, exportPngBase64 } = useSignatureCanvas();
  const [localError, setLocalError] = useState<string | null>(null);

  const handleSubmit = async () => {
    setLocalError(null);
    const pngBase64 = exportPngBase64();
    if (!pngBase64) {
      setLocalError('Vui lòng ký vào khung bên dưới trước khi xác nhận');
      return;
    }
    await onConfirm(pngBase64);
  };

  return (
    <Dialog open={open} onClose={isSubmitting ? undefined : onClose} maxWidth="sm" fullWidth>
      <DialogTitle>
        <Stack direction="row" spacing={1} alignItems="center">
          <DrawRoundedIcon color="primary" />
          <Box>
            <Typography variant="h6" fontWeight={700} lineHeight={1.2}>
              {title}
            </Typography>
            {subtitle && (
              <Typography variant="caption" color="text.secondary">
                {subtitle}
              </Typography>
            )}
          </Box>
        </Stack>
      </DialogTitle>

      <DialogContent dividers>
        <Stack spacing={2}>
          {(localError || errorMessage) && (
            <Alert severity="error">{localError || errorMessage}</Alert>
          )}

          <Typography variant="body2" color="text.secondary">
            Dùng chuột hoặc ngón tay ký trực tiếp vào khung dưới đây. Hệ thống sẽ ghi nhận thời gian ký,
            địa chỉ IP và ghép chữ ký vào file PDF hợp đồng.
          </Typography>

          <Box
            className="rounded-xl border-2 border-dashed border-slate-300 bg-white overflow-hidden"
            sx={{ touchAction: 'none' }}
          >
            <SignatureCanvas
              ref={canvasRef}
              penColor="#0f172a"
              onEnd={handleEndStroke}
              canvasProps={{
                width: 520,
                height: 210,
                style: { width: '100%', height: 210, display: 'block' },
              }}
            />
          </Box>

          <Stack direction="row" justifyContent="space-between" alignItems="center">
            <Typography variant="caption" color="text.secondary">
              {hasStroke ? 'Đã có nét chữ ký' : 'Khung ký đang trống'}
            </Typography>
            <Button
              size="small"
              color="inherit"
              startIcon={<ClearRoundedIcon fontSize="small" />}
              onClick={clear}
              disabled={isSubmitting}
            >
              Xóa ký lại
            </Button>
          </Stack>
        </Stack>
      </DialogContent>

      <DialogActions sx={{ px: 3, py: 1.5 }}>
        <Button onClick={onClose} disabled={isSubmitting}>
          Hủy
        </Button>
        <Button
          variant="contained"
          disabled={isSubmitting || !hasStroke}
          onClick={handleSubmit}
        >
          {isSubmitting ? 'Đang lưu chữ ký...' : 'Xác nhận ký điện tử'}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
