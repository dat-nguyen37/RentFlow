import AccountBalanceWalletRoundedIcon from '@mui/icons-material/AccountBalanceWalletRounded';
import AddRoundedIcon from '@mui/icons-material/AddRounded';
import DeleteOutlineRoundedIcon from '@mui/icons-material/DeleteOutlineRounded';
import EditRoundedIcon from '@mui/icons-material/EditRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Grid2 as Grid,
  IconButton,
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
  useCreateExpenseMutation,
  useDeleteExpenseMutation,
  useExpensesQuery,
  useMonthlyCashflowQuery,
  useUpdateExpenseMutation,
} from '@/features/expenses/hooks/useExpenses';
import type {
  BuildingExpense,
  ExpenseCategory,
  ExpensePayload,
} from '@/features/expenses/types/expense.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { AppTablePagination } from '@/shared/components/AppTablePagination';
import { EXPENSE_CATEGORY_LABELS } from '@/shared/constants/statusMaps';
import { useTablePagination } from '@/shared/hooks/useTablePagination';
import { formatDate, formatVnd } from '@/shared/utils/format';

function currentMonth(): string {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
}

export function ExpensesPage() {
  const [buildingId, setBuildingId] = useState('');
  const [month, setMonth] = useState(currentMonth);
  const [categoryFilter, setCategoryFilter] = useState<ExpenseCategory | ''>('');

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editingExpense, setEditingExpense] = useState<BuildingExpense | null>(null);
  const [form, setForm] = useState<ExpensePayload>({
    buildingId: '',
    category: 'REPAIR',
    title: '',
    amount: 0,
    expenseDate: new Date().toISOString().slice(0, 10),
    notes: '',
  });
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const { data: buildings = [] } = useBuildingsQuery();
  const { data: expenses = [], isLoading } = useExpensesQuery({
    buildingId: buildingId || undefined,
    month: month || undefined,
    category: categoryFilter || undefined,
  });
  const { data: cashflow } = useMonthlyCashflowQuery({
    buildingId: buildingId || undefined,
    month: month || undefined,
  });

  const createMutation = useCreateExpenseMutation();
  const updateMutation = useUpdateExpenseMutation();
  const deleteMutation = useDeleteExpenseMutation();
  const pagination = useTablePagination(expenses, 10);

  const openCreate = () => {
    setEditingExpense(null);
    setErrorMessage(null);
    setForm({
      buildingId: buildingId || buildings[0]?.id || '',
      category: 'REPAIR',
      title: '',
      amount: 0,
      expenseDate: new Date().toISOString().slice(0, 10),
      notes: '',
    });
    setDialogOpen(true);
  };

  const openEdit = (expense: BuildingExpense) => {
    setEditingExpense(expense);
    setErrorMessage(null);
    setForm({
      buildingId: expense.buildingId,
      roomId: expense.roomId ?? undefined,
      category: expense.category,
      title: expense.title,
      amount: expense.amount,
      expenseDate: expense.expenseDate,
      notes: expense.notes ?? '',
    });
    setDialogOpen(true);
  };

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setErrorMessage(null);
    const payload: ExpensePayload = {
      ...form,
      amount: Number(form.amount) || 0,
    };
    try {
      if (editingExpense) {
        await updateMutation.mutateAsync({ expenseId: editingExpense.id, payload });
      } else {
        await createMutation.mutateAsync(payload);
      }
      setDialogOpen(false);
    } catch (err) {
      setErrorMessage(extractApiErrorMessage(err, 'Không thể lưu khoản chi vận hành'));
    }
  };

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
            Quản lý Thu – Chi vận hành
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Theo dõi điện nước tổng, bảo trì, lương quản lý và tự động tính lợi nhuận ròng hàng tháng.
          </Typography>
        </Box>

        <Button
          variant="contained"
          startIcon={<AddRoundedIcon />}
          disabled={buildings.length === 0}
          onClick={openCreate}
        >
          Ghi nhận khoản chi
        </Button>
      </Stack>

      {/* Cashflow KPIs */}
      <Grid container spacing={2}>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Tổng Thu tháng {month}
              </Typography>
              <Typography variant="h5" fontWeight={800} color="success.main">
                {formatVnd(cashflow?.totalCollected ?? 0)}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Tổng Chi vận hành tháng {month}
              </Typography>
              <Typography variant="h5" fontWeight={800} color="error.main">
                {formatVnd(cashflow?.totalExpenses ?? 0)}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 4 }}>
          <Card variant="outlined" sx={{ borderRadius: 3 }}>
            <CardContent>
              <Typography variant="caption" color="text.secondary">
                Lợi nhuận ròng (Thu − Chi)
              </Typography>
              <Typography
                variant="h5"
                fontWeight={800}
                color={(cashflow?.netProfit ?? 0) >= 0 ? 'primary.main' : 'error.main'}
              >
                {formatVnd(cashflow?.netProfit ?? 0)}
              </Typography>
            </CardContent>
          </Card>
        </Grid>
      </Grid>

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
                  {b.name} ({b.code})
                </MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid size={{ xs: 12, sm: 4 }}>
            <TextField
              label="Tháng thống kê"
              type="month"
              size="small"
              slotProps={{ inputLabel: { shrink: true } }}
              value={month}
              onChange={(e) => setMonth(e.target.value)}
              fullWidth
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 4 }}>
            <TextField
              select
              size="small"
              label="Danh mục chi phí"
              value={categoryFilter}
              onChange={(e) => setCategoryFilter(e.target.value as ExpenseCategory | '')}
              fullWidth
            >
              <MenuItem value="">Tất cả danh mục</MenuItem>
              {Object.entries(EXPENSE_CATEGORY_LABELS).map(([k, label]) => (
                <MenuItem key={k} value={k}>
                  {label}
                </MenuItem>
              ))}
            </TextField>
          </Grid>
        </Grid>
      </Card>

      {isLoading ? (
        <Box className="py-12 flex justify-center">
          <CircularProgress />
        </Box>
      ) : expenses.length === 0 ? (
        <Card variant="outlined" sx={{ borderRadius: 3, p: 5, textAlign: 'center' }}>
          <AccountBalanceWalletRoundedIcon sx={{ fontSize: 48, color: 'text.disabled', mb: 1 }} />
          <Typography variant="h6" fontWeight={700} gutterBottom>
            Chưa có khoản chi nào trong tháng {month}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Ghi nhận tiền điện tổng, nước tổng, sửa chữa hay lương quản lý để hệ thống tính lợi nhuận ròng chính xác.
          </Typography>
        </Card>
      ) : (
        <TableContainer component={Card} variant="outlined" sx={{ borderRadius: 3 }}>
          <Table size="small">
            <TableHead sx={{ bgcolor: 'grey.50' }}>
              <TableRow>
                <TableCell>Ngày chi</TableCell>
                <TableCell>Khoản chi</TableCell>
                <TableCell>Khu trọ</TableCell>
                <TableCell>Danh mục</TableCell>
                <TableCell align="right">Số tiền</TableCell>
                <TableCell align="right">Thao tác</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {pagination.paginatedItems.map((exp) => (
                <TableRow key={exp.id} hover>
                  <TableCell>{formatDate(exp.expenseDate)}</TableCell>
                  <TableCell>
                    <Typography variant="body2" fontWeight={600}>
                      {exp.title}
                    </Typography>
                    {exp.notes && (
                      <Typography variant="caption" color="text.secondary">
                        {exp.notes}
                      </Typography>
                    )}
                  </TableCell>
                  <TableCell>{exp.buildingName}</TableCell>
                  <TableCell>
                    <Chip
                      size="small"
                      variant="outlined"
                      label={EXPENSE_CATEGORY_LABELS[exp.category] ?? exp.category}
                    />
                  </TableCell>
                  <TableCell align="right">
                    <Typography variant="body2" fontWeight={700} color="error.main">
                      - {formatVnd(exp.amount)}
                    </Typography>
                  </TableCell>
                  <TableCell align="right">
                    <IconButton size="small" onClick={() => openEdit(exp)}>
                      <EditRoundedIcon fontSize="small" />
                    </IconButton>
                    <IconButton
                      size="small"
                      color="error"
                      disabled={deleteMutation.isPending}
                      onClick={() => deleteMutation.mutate(exp.id)}
                    >
                      <DeleteOutlineRoundedIcon fontSize="small" />
                    </IconButton>
                  </TableCell>
                </TableRow>
              ))}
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

      {/* Expense Form Dialog */}
      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} maxWidth="sm" fullWidth>
        <form onSubmit={handleSubmit}>
          <DialogTitle>
            {editingExpense ? 'Cập nhật khoản chi vận hành' : 'Ghi nhận khoản chi vận hành mới'}
          </DialogTitle>
          <DialogContent dividers>
            <Stack spacing={2} sx={{ mt: 0.5 }}>
              {errorMessage && <Alert severity="error">{errorMessage}</Alert>}
              <Grid container spacing={2}>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    select
                    label="Khu trọ"
                    size="small"
                    value={form.buildingId}
                    onChange={(e) => setForm((prev) => ({ ...prev, buildingId: e.target.value }))}
                    required
                    fullWidth
                  >
                    {buildings.map((b) => (
                      <MenuItem key={b.id} value={b.id}>
                        {b.name}
                      </MenuItem>
                    ))}
                  </TextField>
                </Grid>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    select
                    label="Danh mục chi"
                    size="small"
                    value={form.category}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, category: e.target.value as ExpenseCategory }))
                    }
                    fullWidth
                  >
                    {Object.entries(EXPENSE_CATEGORY_LABELS).map(([k, label]) => (
                      <MenuItem key={k} value={k}>
                        {label}
                      </MenuItem>
                    ))}
                  </TextField>
                </Grid>
                <Grid size={{ xs: 12 }}>
                  <TextField
                    label="Tiêu đề khoản chi"
                    placeholder="VD: Hóa đơn điện tổng EVN tháng 12"
                    size="small"
                    value={form.title}
                    onChange={(e) => setForm((prev) => ({ ...prev, title: e.target.value }))}
                    required
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    label="Số tiền (VNĐ)"
                    type="number"
                    size="small"
                    slotProps={{ htmlInput: { min: 1, step: 'any' } }}
                    value={form.amount}
                    onChange={(e) => setForm((prev) => ({ ...prev, amount: Number(e.target.value) }))}
                    required
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12, sm: 6 }}>
                  <TextField
                    label="Ngày chi"
                    type="date"
                    size="small"
                    slotProps={{ inputLabel: { shrink: true } }}
                    value={form.expenseDate}
                    onChange={(e) => setForm((prev) => ({ ...prev, expenseDate: e.target.value }))}
                    required
                    fullWidth
                  />
                </Grid>
                <Grid size={{ xs: 12 }}>
                  <TextField
                    label="Ghi chú"
                    size="small"
                    multiline
                    minRows={2}
                    value={form.notes ?? ''}
                    onChange={(e) => setForm((prev) => ({ ...prev, notes: e.target.value }))}
                    fullWidth
                  />
                </Grid>
              </Grid>
            </Stack>
          </DialogContent>
          <DialogActions sx={{ px: 3, py: 1.5 }}>
            <Button onClick={() => setDialogOpen(false)}>Hủy</Button>
            <Button
              type="submit"
              variant="contained"
              disabled={createMutation.isPending || updateMutation.isPending}
            >
              {editingExpense ? 'Lưu thay đổi' : 'Ghi nhận chi'}
            </Button>
          </DialogActions>
        </form>
      </Dialog>
    </Stack>
  );
}
