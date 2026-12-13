import BuildRoundedIcon from '@mui/icons-material/BuildRounded';
import DescriptionRoundedIcon from '@mui/icons-material/DescriptionRounded';
import WarningAmberRoundedIcon from '@mui/icons-material/WarningAmberRounded';
import {
  Alert,
  Box,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Grid2 as Grid,
  LinearProgress,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useState } from 'react';
import {
  Bar,
  CartesianGrid,
  ComposedChart,
  Legend,
  Line,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { useCurrentUser } from '@/features/auth/hooks/useAuth';
import { useAuthStore } from '@/features/auth/store/authStore';
import { useBuildingsQuery } from '@/features/buildings/hooks/useBuildings';
import { useDashboardSummaryQuery } from '@/features/dashboard/hooks/useDashboard';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { USER_ROLE_LABELS } from '@/shared/constants/statusMaps';
import { formatVnd } from '@/shared/utils/format';

export function LandlordDashboardPage() {
  const storeUser = useAuthStore((s) => s.user);
  const { data: profile } = useCurrentUser();
  const user = profile ?? storeUser;

  const [buildingId, setBuildingId] = useState('');
  const [months, setMonths] = useState(6);

  const { data: buildings = [] } = useBuildingsQuery();
  const { data: summary, isLoading, error } = useDashboardSummaryQuery({
    buildingId: buildingId || undefined,
    months,
  });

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
            Xin chào, {user?.fullName ?? 'Chủ trọ'}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Báo cáo Doanh thu – Chi phí – Lợi nhuận ròng &amp; Tỷ lệ lấp đầy •{' '}
            <strong>{user ? USER_ROLE_LABELS[user.role] : '—'}</strong>
          </Typography>
        </Box>

        <Stack direction="row" spacing={1.5} flexWrap="wrap">
          <TextField
            select
            size="small"
            label="Khu trọ"
            value={buildingId}
            onChange={(e) => setBuildingId(e.target.value)}
            sx={{ minWidth: 200, bgcolor: 'white' }}
          >
            <MenuItem value="">Tất cả khu trọ</MenuItem>
            {buildings.map((b) => (
              <MenuItem key={b.id} value={b.id}>
                {b.name} ({b.code})
              </MenuItem>
            ))}
          </TextField>

          <TextField
            select
            size="small"
            label="Khoảng thời gian"
            value={months}
            onChange={(e) => setMonths(Number(e.target.value))}
            sx={{ minWidth: 140, bgcolor: 'white' }}
          >
            <MenuItem value={3}>3 tháng</MenuItem>
            <MenuItem value={6}>6 tháng</MenuItem>
            <MenuItem value={12}>12 tháng</MenuItem>
          </TextField>
        </Stack>
      </Stack>

      {error && (
        <Alert severity="error">
          {extractApiErrorMessage(error, 'Không thể tải dữ liệu báo cáo')}
        </Alert>
      )}

      {isLoading || !summary ? (
        <Box className="py-16 flex justify-center">
          <CircularProgress />
        </Box>
      ) : (
        <>
          {/* Core KPIs */}
          <Grid container spacing={2}>
            <Grid size={{ xs: 12, sm: 6, lg: 3 }} className="rf-stagger-item" style={{ animationDelay: '0ms' }}>
              <Card
                variant="outlined"
                className="rf-card-interactive"
                sx={{
                  borderRadius: 3.5,
                  background: 'linear-gradient(135deg, #ffffff 0%, #ecfdf5 100%)',
                }}
              >
                <CardContent>
                  <Typography variant="caption" color="text.secondary" fontWeight={600}>
                    Tỷ lệ lấp đầy ({summary.totalBuildings} khu)
                  </Typography>
                  <Typography variant="h4" fontWeight={800} color="primary.main" sx={{ mt: 0.5 }}>
                    {summary.occupancyRate}%
                  </Typography>
                  <LinearProgress
                    variant="determinate"
                    value={summary.occupancyRate}
                    sx={{ my: 1, height: 6, borderRadius: 3 }}
                  />
                  <Typography variant="caption" color="text.secondary">
                    Thuê: <strong>{summary.occupiedRooms}</strong> / {summary.totalRooms} • Trống:{' '}
                    <strong>{summary.availableRooms}</strong>
                  </Typography>
                </CardContent>
              </Card>
            </Grid>

            <Grid size={{ xs: 12, sm: 6, lg: 3 }} className="rf-stagger-item" style={{ animationDelay: '70ms' }}>
              <Card
                variant="outlined"
                className="rf-card-interactive"
                sx={{
                  borderRadius: 3.5,
                  background: 'linear-gradient(135deg, #ffffff 0%, #f0fdf4 100%)',
                }}
              >
                <CardContent>
                  <Typography variant="caption" color="text.secondary" fontWeight={600}>
                    Doanh thu thực thu tháng này
                  </Typography>
                  <Typography variant="h5" fontWeight={800} color="success.main" sx={{ mt: 0.75 }}>
                    {formatVnd(summary.currentMonthRevenue)}
                  </Typography>
                  <Typography variant="caption" color="text.secondary">
                    Chi phí vận hành: {formatVnd(summary.currentMonthExpenses)}
                  </Typography>
                </CardContent>
              </Card>
            </Grid>

            <Grid size={{ xs: 12, sm: 6, lg: 3 }} className="rf-stagger-item" style={{ animationDelay: '140ms' }}>
              <Card
                variant="outlined"
                className="rf-card-interactive"
                sx={{
                  borderRadius: 3.5,
                  background: 'linear-gradient(135deg, #ffffff 0%, #eff6ff 100%)',
                }}
              >
                <CardContent>
                  <Typography variant="caption" color="text.secondary" fontWeight={600}>
                    Lợi nhuận ròng tháng này
                  </Typography>
                  <Typography
                    variant="h5"
                    fontWeight={800}
                    color={summary.currentMonthNetProfit >= 0 ? 'primary.main' : 'error.main'}
                    sx={{ mt: 0.75 }}
                  >
                    {formatVnd(summary.currentMonthNetProfit)}
                  </Typography>
                  <Typography variant="caption" color="text.secondary">
                    Thu thực tế − Chi phí vận hành
                  </Typography>
                </CardContent>
              </Card>
            </Grid>

            <Grid size={{ xs: 12, sm: 6, lg: 3 }} className="rf-stagger-item" style={{ animationDelay: '210ms' }}>
              <Card
                variant="outlined"
                className="rf-card-interactive"
                sx={{
                  borderRadius: 3.5,
                  background: 'linear-gradient(135deg, #ffffff 0%, #fef2f2 100%)',
                }}
              >
                <CardContent>
                  <Typography variant="caption" color="text.secondary" fontWeight={600}>
                    Công nợ chưa thu
                  </Typography>
                  <Typography variant="h5" fontWeight={800} color="error.main" sx={{ mt: 0.75 }}>
                    {formatVnd(summary.totalUnpaidDebt)}
                  </Typography>
                  <Typography variant="caption" color="text.secondary">
                    {summary.overdueInvoiceCount} hóa đơn quá hạn
                  </Typography>
                </CardContent>
              </Card>
            </Grid>
          </Grid>

          {/* Operational Alert Chips */}
          <Stack direction="row" spacing={1.5} flexWrap="wrap" useFlexGap>
            <Chip
              icon={<WarningAmberRoundedIcon />}
              label={`${summary.overdueInvoiceCount} hóa đơn quá hạn`}
              color={summary.overdueInvoiceCount > 0 ? 'error' : 'default'}
              variant="outlined"
            />
            <Chip
              icon={<BuildRoundedIcon />}
              label={`${summary.openMaintenanceCount} sự cố đang mở`}
              color={summary.openMaintenanceCount > 0 ? 'warning' : 'default'}
              variant="outlined"
            />
            <Chip
              icon={<DescriptionRoundedIcon />}
              label={`${summary.expiringContractsCount} hợp đồng hết hạn trong 30 ngày`}
              color={summary.expiringContractsCount > 0 ? 'info' : 'default'}
              variant="outlined"
            />
          </Stack>

          {/* Recharts Monthly Profit Chart */}
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent sx={{ p: 3 }}>
              <Typography variant="subtitle1" fontWeight={700} gutterBottom>
                Biểu đồ Doanh thu – Chi phí – Lợi nhuận ròng ({months} tháng gần nhất)
              </Typography>
              <Typography variant="caption" color="text.secondary" display="block" sx={{ mb: 2 }}>
                Đơn vị: VNĐ (tự động tổng hợp từ Giao dịch thanh toán &amp; Chi phí vận hành)
              </Typography>

              <Box sx={{ width: '100%', height: 340 }}>
                <ResponsiveContainer width="100%" height="100%">
                  <ComposedChart
                    data={summary.monthlyTrend}
                    margin={{ top: 10, right: 16, left: 10, bottom: 5 }}
                  >
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="month" tick={{ fontSize: 12 }} />
                    <YAxis
                      tick={{ fontSize: 12 }}
                      tickFormatter={(v: number) =>
                        Math.abs(v) >= 1_000_000
                          ? `${(v / 1_000_000).toFixed(1)}tr`
                          : `${Math.round(v / 1_000)}k`
                      }
                    />
                    <Tooltip
                      formatter={(value) =>
                        formatVnd(typeof value === 'number' ? value : Number(value ?? 0))
                      }
                    />
                    <Legend />
                    <Bar dataKey="revenue" name="Doanh thu" fill="#10b981" radius={[6, 6, 0, 0]} />
                    <Bar dataKey="expenses" name="Chi phí" fill="#f87171" radius={[6, 6, 0, 0]} />
                    <Line
                      type="monotone"
                      dataKey="netProfit"
                      name="Lợi nhuận ròng"
                      stroke="#2563eb"
                      strokeWidth={3}
                      dot={{ r: 4 }}
                    />
                  </ComposedChart>
                </ResponsiveContainer>
              </Box>
            </CardContent>
          </Card>
        </>
      )}
    </Stack>
  );
}
