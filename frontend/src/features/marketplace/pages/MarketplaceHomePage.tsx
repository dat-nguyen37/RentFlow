import CheckCircleOutlineRoundedIcon from '@mui/icons-material/CheckCircleOutlineRounded';
import SearchRoundedIcon from '@mui/icons-material/SearchRounded';
import { Box, Button, Card, CardContent, Chip, Container, Grid2, Stack, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';

const HIGHLIGHTS = [
  {
    title: 'Tìm phòng trực quan & Đặt lịch xem',
    desc: 'Xem ảnh thực tế, diện tích, giá điện nước minh bạch và đặt lịch xem hoặc cọc giữ chỗ trực tuyến.',
  },
  {
    title: 'Hợp đồng điện tử & Bàn giao tài sản',
    desc: 'Ký tay trên điện thoại, lưu danh mục nội thất rõ ràng và xuất bản sao PDF tự động qua email.',
  },
  {
    title: 'Chốt điện nước có ảnh & VietQR',
    desc: 'Đối chiếu ảnh chụp công tơ hằng tháng, quét mã VietQR tự động điền số tiền và nội dung chuyển khoản.',
  },
];

export function MarketplaceHomePage() {
  return (
    <Box>
      <Box className="bg-gradient-to-br from-emerald-700 via-emerald-600 to-teal-600 text-white py-14 sm:py-20">
        <Container maxWidth="lg">
          <Stack spacing={3} maxWidth={720}>
            <Chip
              label="Nền tảng Quản lý & Cho thuê Nhà trọ Việt Nam"
              sx={{
                alignSelf: 'flex-start',
                bgcolor: 'rgba(255,255,255,0.16)',
                color: 'white',
                fontWeight: 600,
              }}
            />
            <Typography variant="h3" fontWeight={700} sx={{ fontSize: { xs: '1.85rem', sm: '2.75rem' }, lineHeight: 1.2 }}>
              Tìm phòng trọ ưng ý, vận hành khu trọ thảnh thơi cùng RentFlow
            </Typography>
            <Typography variant="body1" sx={{ color: 'rgba(255,255,255,0.9)' }}>
              Kết nối liền mạch từ tin đăng phòng trống, đặt lịch xem phòng, ký hợp đồng điện tử đến chốt điện nước
              và thanh toán VietQR hằng tháng.
            </Typography>
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} pt={1}>
              <Button
                component={RouterLink}
                to="/register"
                variant="contained"
                size="large"
                sx={{ bgcolor: 'white', color: 'emerald.800', fontWeight: 700, '&:hover': { bgcolor: '#ecfdf5' } }}
              >
                Bắt đầu miễn phí cho Chủ trọ
              </Button>
              <Button
                component={RouterLink}
                to="/login"
                variant="outlined"
                size="large"
                startIcon={<SearchRoundedIcon />}
                sx={{ borderColor: 'rgba(255,255,255,0.65)', color: 'white', '&:hover': { borderColor: 'white' } }}
              >
                Đăng nhập tài khoản
              </Button>
            </Stack>
          </Stack>
        </Container>
      </Box>

      <Container maxWidth="lg" className="py-12">
        <Grid2 container spacing={3}>
          {HIGHLIGHTS.map((item) => (
            <Grid2 key={item.title} size={{ xs: 12, md: 4 }}>
              <Card elevation={0} className="h-full border border-slate-200 rounded-2xl">
                <CardContent className="p-6">
                  <Stack spacing={1.5}>
                    <CheckCircleOutlineRoundedIcon color="primary" />
                    <Typography variant="subtitle1" fontWeight={700}>
                      {item.title}
                    </Typography>
                    <Typography variant="body2" color="text.secondary">
                      {item.desc}
                    </Typography>
                  </Stack>
                </CardContent>
              </Card>
            </Grid2>
          ))}
        </Grid2>
      </Container>
    </Box>
  );
}
