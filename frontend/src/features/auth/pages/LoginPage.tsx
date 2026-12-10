import ApartmentRoundedIcon from '@mui/icons-material/ApartmentRounded';
import VisibilityOffRoundedIcon from '@mui/icons-material/VisibilityOffRounded';
import VisibilityRoundedIcon from '@mui/icons-material/VisibilityRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Container,
  IconButton,
  InputAdornment,
  Link,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useFormik } from 'formik';
import { useState } from 'react';
import { Link as RouterLink, useLocation, useNavigate } from 'react-router-dom';
import * as Yup from 'yup';
import { useLoginMutation } from '@/features/auth/hooks/useAuth';
import { getHomePathByRole } from '@/features/auth/store/authStore';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';

const loginSchema = Yup.object({
  identifier: Yup.string().trim().required('Vui lòng nhập email hoặc số điện thoại'),
  password: Yup.string().required('Vui lòng nhập mật khẩu'),
});

export function LoginPage() {
  const [showPassword, setShowPassword] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();
  const loginMutation = useLoginMutation();

  const fromPath = (location.state as { from?: string } | null)?.from;

  const formik = useFormik({
    initialValues: {
      identifier: '',
      password: '',
    },
    validationSchema: loginSchema,
    onSubmit: async (values) => {
      try {
        const result = await loginMutation.mutateAsync(values);
        const destination = fromPath && fromPath !== '/login' ? fromPath : getHomePathByRole(result.user.role);
        navigate(destination, { replace: true });
      } catch {
        // Error is exposed via loginMutation.error
      }
    },
  });

  return (
    <Container maxWidth="sm" className="py-10 sm:py-16">
      <Card elevation={0} className="border border-slate-200 rounded-2xl shadow-sm">
        <CardContent className="p-6 sm:p-8">
          <Stack spacing={3}>
            <Stack alignItems="center" spacing={1} className="text-center">
              <Box className="w-12 h-12 rounded-2xl bg-emerald-600 text-white flex items-center justify-center shadow-sm">
                <ApartmentRoundedIcon />
              </Box>
              <Typography variant="h5" fontWeight={700}>
                Đăng nhập RentFlow
              </Typography>
              <Typography variant="body2" color="text.secondary">
                Dành cho Chủ trọ, Quản lý khu và Khách đang thuê phòng
              </Typography>
            </Stack>

            {loginMutation.isError && (
              <Alert severity="error">
                {extractApiErrorMessage(loginMutation.error, 'Đăng nhập thất bại, vui lòng kiểm tra lại thông tin')}
              </Alert>
            )}

            <Box component="form" onSubmit={formik.handleSubmit} noValidate>
              <Stack spacing={2.25}>
                <TextField
                  fullWidth
                  id="identifier"
                  name="identifier"
                  label="Email hoặc Số điện thoại"
                  placeholder="vd: chutro@rentflow.vn hoặc 0901234567"
                  value={formik.values.identifier}
                  onChange={formik.handleChange}
                  onBlur={formik.handleBlur}
                  error={formik.touched.identifier && Boolean(formik.errors.identifier)}
                  helperText={formik.touched.identifier && formik.errors.identifier}
                  autoComplete="username"
                />

                <TextField
                  fullWidth
                  id="password"
                  name="password"
                  label="Mật khẩu"
                  type={showPassword ? 'text' : 'password'}
                  value={formik.values.password}
                  onChange={formik.handleChange}
                  onBlur={formik.handleBlur}
                  error={formik.touched.password && Boolean(formik.errors.password)}
                  helperText={formik.touched.password && formik.errors.password}
                  autoComplete="current-password"
                  slotProps={{
                    input: {
                      endAdornment: (
                        <InputAdornment position="end">
                          <IconButton
                            onClick={() => setShowPassword((prev) => !prev)}
                            edge="end"
                            aria-label="Hiện hoặc ẩn mật khẩu"
                          >
                            {showPassword ? <VisibilityOffRoundedIcon /> : <VisibilityRoundedIcon />}
                          </IconButton>
                        </InputAdornment>
                      ),
                    },
                  }}
                />

                <Button
                  type="submit"
                  variant="contained"
                  size="large"
                  fullWidth
                  disabled={loginMutation.isPending}
                  sx={{ py: 1.4, fontWeight: 600 }}
                >
                  {loginMutation.isPending ? 'Đang đăng nhập...' : 'Đăng nhập'}
                </Button>
              </Stack>
            </Box>

            <Typography variant="body2" color="text.secondary" className="text-center">
              Bạn là Chủ trọ mới?{' '}
              <Link component={RouterLink} to="/register" fontWeight={600} underline="hover">
                Đăng ký tài khoản miễn phí
              </Link>
            </Typography>
          </Stack>
        </CardContent>
      </Card>
    </Container>
  );
}
