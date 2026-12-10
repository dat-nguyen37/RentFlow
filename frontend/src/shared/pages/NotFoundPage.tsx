import { Button, Container, Stack, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';

export function NotFoundPage() {
  return (
    <Container maxWidth="sm" className="py-20 text-center">
      <Stack spacing={2.5} alignItems="center">
        <Typography variant="h3" fontWeight={700} color="primary">
          404
        </Typography>
        <Typography variant="h6" fontWeight={600}>
          Không tìm thấy trang yêu cầu
        </Typography>
        <Typography variant="body2" color="text.secondary">
          Đường dẫn không tồn tại hoặc tính năng đang được triển khai ở các Phase tiếp theo.
        </Typography>
        <Button component={RouterLink} to="/" variant="contained">
          Về trang chủ
        </Button>
      </Stack>
    </Container>
  );
}
