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
import { Link as RouterLink, useNavigate } from 'react-router-dom';
import * as Yup from 'yup';
import { useRegisterOwnerMutation } from '@/features/auth/hooks/useAuth';
import { getHomePathByRole } from '@/features/auth/store/authStore';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';

const registerSchema = Yup.object({
  fullName: Yup.string()
    .trim()
    .min(2, 'Họ và tên phải có ít nhất 2 ký tự')
    .max(150, 'Họ và tên tối đa 150 ký tự')
    .required('Vui lòng nhập họ và tên'),
  email: Yup.string().trim().email('Email không đúng định dạng').required('Vui lòng nhập email'),
  phone: Yup.string()
    .trim()
    .matches(/^(0|\+84)[0-9]{9,10}$/, 'Số điện thoại Việt Nam không hợp lệ')
    .required('Vui lòng nhập số điện thoại'),
  password: Yup.string()
    .min(8, 'Mật khẩu phải có ít nhất 8 ký tự')
    .required('Vui lòng nhập mật khẩu'),
  confirmPassword: Yup.string()
    .oneOf([Yup.ref('password')], 'Mật khẩu xác nhận không khớp')
    .required('Vui lòng xác nhận mật khẩu'),
});

export function RegisterOwnerPage() {
  const [showPassword, setShowPassword] = useState(false);
  const navigate = useNavigate();
  const registerMutation = useRegisterOwnerMutation();

  const formik = useFormik({
    initialValues: {
      fullName: '',
      email: '',
      phone: '',
      password: '',
      confirmPassword: '',
    },
    validationSchema: registerSchema,
    onSubmit: async (values) => {
      try {
        const result = await registerMutation.mutateAsync({
          fullName: values.fullName,
          email: values.email,
          phone: values.phone,
          password: values.password,
        });
        navigate(getHomePathByRole(result.user.role), { replace: true });
      } catch {
        // Handled by registerMutation.error
      }
    },
  });

  return (
    <Container maxWidth="sm" className="py-10 sm:py-14">
      <Card elevation={0} className="border border-slate-200 rounded-2xl shadow-sm">
        <CardContent className="p-6 sm:p-8">
          <Stack spacing={3}>
            <Stack alignItems="center" spacing={1} className="text-center">
              <Box className="w-12 h-12 rounded-2xl bg-emerald-600 text-white flex items-center justify-center shadow-sm">
                <ApartmentRoundedIcon />
              </Box>
              <Typography variant="h5" fontWeight={700}>
                Đăng ký tài khoản Chủ trọ
              </Typography>
              <Typography variant="body2" color="text.secondary">
                Quản lý khu trọ, hợp đồng điện tử và thu tiền VietQR chuyên nghiệp
              </Typography>
            </Stack>

            {registerMutation.isError && (
              <Alert severity="error">
                {extractApiErrorMessage(registerMutation.error, 'Đăng ký thất bại, vui lòng kiểm tra lại thông tin')}
              </Alert>
            )}

            <Box component="form" onSubmit={formik.handleSubmit} noValidate>
              <Stack spacing={2}>
                <TextField
                  fullWidth
                  id="fullName"
                  name="fullName"
                  label="Họ và tên Chủ trọ"
                  placeholder="vd: Nguyễn Minh Tuấn"
                  value={formik.values.fullName}
                  onChange={formik.handleChange}
                  onBlur={formik.handleBlur}
                  error={formik.touched.fullName && Boolean(formik.errors.fullName)}
                  helperText={formik.touched.fullName && formik.errors.fullName}
                />

                <TextField
                  fullWidth
                  id="email"
                  name="email"
                  label="Email"
                  placeholder="chutro@example.com"
                  value={formik.values.email}
                  onChange={formik.handleChange}
                  onBlur={formik.handleBlur}
                  error={formik.touched.email && Boolean(formik.errors.email)}
                  helperText={formik.touched.email && formik.errors.email}
                  autoComplete="email"
                />

                <TextField
                  fullWidth
                  id="phone"
                  name="phone"
                  label="Số điện thoại"
                  placeholder="0901234567"
                  value={formik.values.phone}
                  onChange={formik.handleChange}
                  onBlur={formik.handleBlur}
                  error={formik.touched.phone && Boolean(formik.errors.phone)}
                  helperText={formik.touched.phone && formik.errors.phone}
                  autoComplete="tel"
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
                  autoComplete="new-password"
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

                <TextField
                  fullWidth
                  id="confirmPassword"
                  name="confirmPassword"
                  label="Xác nhận mật khẩu"
                  type={showPassword ? 'text' : 'password'}
                  value={formik.values.confirmPassword}
                  onChange={formik.handleChange}
                  onBlur={formik.handleBlur}
                  error={formik.touched.confirmPassword && Boolean(formik.errors.confirmPassword)}
                  helperText={formik.touched.confirmPassword && formik.errors.confirmPassword}
                  autoComplete="new-password"
                />

                <Button
                  type="submit"
                  variant="contained"
                  size="large"
                  fullWidth
                  disabled={registerMutation.isPending}
                  sx={{ py: 1.4, fontWeight: 600 }}
                >
                  {registerMutation.isPending ? 'Đang khởi tạo tài khoản...' : 'Tạo tài khoản Chủ trọ'}
                </Button>
              </Stack>
            </Box>

            <Typography variant="body2" color="text.secondary" className="text-center">
              Đã có tài khoản?{' '}
              <Link component={RouterLink} to="/login" fontWeight={600} underline="hover">
                Đăng nhập ngay
              </Link>
            </Typography>
          </Stack>
        </CardContent>
      </Card>
    </Container>
  );
}
