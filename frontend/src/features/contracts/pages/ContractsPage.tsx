import AddRoundedIcon from '@mui/icons-material/AddRounded';
import CheckCircleRoundedIcon from '@mui/icons-material/CheckCircleRounded';
import DescriptionRoundedIcon from '@mui/icons-material/DescriptionRounded';
import PictureAsPdfRoundedIcon from '@mui/icons-material/PictureAsPdfRounded';
import VisibilityRoundedIcon from '@mui/icons-material/VisibilityRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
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
import { useState } from 'react';
import { useBuildingsQuery } from '@/features/buildings/hooks/useBuildings';
import { ContractDetailDrawer } from '@/features/contracts/components/ContractDetailDrawer';
import { CreateContractDialog } from '@/features/contracts/components/CreateContractDialog';
import { useManageContractsQuery } from '@/features/contracts/hooks/useContracts';
import type { ContractStatus } from '@/features/contracts/types/contract.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { AppTablePagination } from '@/shared/components/AppTablePagination';
import { CONTRACT_STATUS_MAP } from '@/shared/constants/statusMaps';
import { useTablePagination } from '@/shared/hooks/useTablePagination';
import { formatDate, formatVnd } from '@/shared/utils/format';

export function ContractsPage() {
  const [buildingId, setBuildingId] = useState('');
  const [statusFilter, setStatusFilter] = useState<ContractStatus | ''>('');
  const [createOpen, setCreateOpen] = useState(false);
  const [selectedContractId, setSelectedContractId] = useState<string | null>(null);

  const { data: buildings = [] } = useBuildingsQuery();
  const {
    data: contracts = [],
    isLoading,
    error,
  } = useManageContractsQuery({
    buildingId: buildingId || undefined,
    status: statusFilter || undefined,
  });

  const activeCount = contracts.filter((c) => c.status === 'ACTIVE').length;
  const pendingSignCount = contracts.filter((c) => c.status === 'PENDING_SIGNATURES').length;
  const terminatedCount = contracts.filter((c) => c.status === 'TERMINATED').length;
  const pagination = useTablePagination(contracts, 10);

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
            Hợp đồng điện tử &amp; Thanh lý hoàn cọc
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Lập hợp đồng từ phòng trống hoặc đơn giữ chỗ, ký tay trên trình duyệt, xuất PDF có chữ ký
            và thanh lý hoàn cọc minh bạch.
          </Typography>
        </Box>

        <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => setCreateOpen(true)}>
          Lập hợp đồng mới
        </Button>
      </Stack>

      <Grid container spacing={2}>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Đang hiệu lực
              </Typography>
              <Typography variant="h4" fontWeight={700} color="success.main">
                {activeCount}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Chờ ký điện tử
              </Typography>
              <Typography variant="h4" fontWeight={700} color="warning.main">
                {pendingSignCount}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Đã thanh lý
              </Typography>
              <Typography variant="h4" fontWeight={700} color="text.secondary">
                {terminatedCount}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
      </Grid>

      <Card variant="outlined" sx={{ borderRadius: 3, p: 2 }}>
        <Grid container spacing={2}>
          <Grid size={{ xs: 12, sm: 6 }}>
            <TextField
              select
              size="small"
              label="Lọc theo khu trọ"
              value={buildingId}
              onChange={(e) => setBuildingId(e.target.value)}
              fullWidth
            >
              <MenuItem value="">Tất cả khu trọ</MenuItem>
              {buildings.map((b) => (
                <MenuItem key={b.id} value={b.id}>
                  {b.name} ({b.code})
                </MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid size={{ xs: 12, sm: 6 }}>
            <TextField
              select
              size="small"
              label="Trạng thái hợp đồng"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value as ContractStatus | '')}
              fullWidth
            >
              <MenuItem value="">Tất cả trạng thái</MenuItem>
              {Object.entries(CONTRACT_STATUS_MAP).map(([key, meta]) => (
                <MenuItem key={key} value={key}>
                  {meta.label}
                </MenuItem>
              ))}
            </TextField>
          </Grid>
        </Grid>
      </Card>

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
        <Card variant="outlined" sx={{ borderRadius: 3, p: 5, textAlign: 'center' }}>
          <DescriptionRoundedIcon sx={{ fontSize: 48, color: 'text.disabled', mb: 1 }} />
          <Typography variant="h6" fontWeight={700} gutterBottom>
            Chưa có hợp đồng nào
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
            Nhấn &quot;Lập hợp đồng mới&quot; để tạo hợp đồng từ phòng trống hoặc chuyển đổi từ đơn Đặt giữ chỗ.
          </Typography>
          <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => setCreateOpen(true)}>
            Lập hợp đồng đầu tiên
          </Button>
        </Card>
      ) : (
        <TableContainer component={Card} variant="outlined" sx={{ borderRadius: 3 }}>
          <Table size="small">
            <TableHead sx={{ bgcolor: 'grey.50' }}>
              <TableRow>
                <TableCell>Mã HĐ &amp; Phòng</TableCell>
                <TableCell>Khách thuê</TableCell>
                <TableCell>Thời hạn &amp; Giá thuê</TableCell>
                <TableCell>Chữ ký điện tử</TableCell>
                <TableCell>Trạng thái</TableCell>
                <TableCell align="right">Thao tác</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {pagination.paginatedItems.map((contract) => {
                const meta = CONTRACT_STATUS_MAP[contract.status];
                return (
                  <TableRow key={contract.id} hover>
                    <TableCell>
                      <Typography variant="body2" fontWeight={700}>
                        {contract.contractCode}
                      </Typography>
                      <Typography variant="caption" color="text.secondary">
                        {contract.buildingName} • Phòng {contract.roomNumber}
                      </Typography>
                    </TableCell>
                    <TableCell>
                      <Typography variant="body2" fontWeight={600}>
                        {contract.tenantFullName}
                      </Typography>
                      <Typography variant="caption" color="text.secondary">
                        {contract.tenantPhone} • {contract.activeMemberCount} người ở
                      </Typography>
                    </TableCell>
                    <TableCell>
                      <Typography variant="body2" fontWeight={700} color="primary.main">
                        {formatVnd(contract.monthlyRent)}/tháng
                      </Typography>
                      <Typography variant="caption" color="text.secondary">
                        {formatDate(contract.startDate)} → {formatDate(contract.endDate)}
                      </Typography>
                    </TableCell>
                    <TableCell>
                      <Stack direction="row" spacing={0.5} flexWrap="wrap" useFlexGap>
                        <Chip
                          size="small"
                          label="Chủ trọ"
                          color={contract.landlordSigned ? 'success' : 'default'}
                          icon={contract.landlordSigned ? <CheckCircleRoundedIcon /> : undefined}
                          variant={contract.landlordSigned ? 'filled' : 'outlined'}
                        />
                        <Chip
                          size="small"
                          label="Khách thuê"
                          color={contract.tenantSigned ? 'success' : 'default'}
                          icon={contract.tenantSigned ? <CheckCircleRoundedIcon /> : undefined}
                          variant={contract.tenantSigned ? 'filled' : 'outlined'}
                        />
                        {contract.hasContractPdf && (
                          <Chip size="small" icon={<PictureAsPdfRoundedIcon />} label="PDF" color="info" />
                        )}
                      </Stack>
                    </TableCell>
                    <TableCell>
                      <Chip size="small" label={meta?.label ?? contract.status} color={meta?.color ?? 'default'} />
                    </TableCell>
                    <TableCell align="right">
                      <Button
                        size="small"
                        variant="outlined"
                        startIcon={<VisibilityRoundedIcon />}
                        onClick={() => setSelectedContractId(contract.id)}
                      >
                        Chi tiết / Ký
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

      <CreateContractDialog open={createOpen} onClose={() => setCreateOpen(false)} />

      <ContractDetailDrawer
        contractId={selectedContractId}
        onClose={() => setSelectedContractId(null)}
      />
    </Stack>
  );
}
