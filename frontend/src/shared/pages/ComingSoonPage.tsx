import ConstructionRoundedIcon from '@mui/icons-material/ConstructionRounded';
import { Box, Card, CardContent, Stack, Typography } from '@mui/material';

interface ComingSoonPageProps {
  title: string;
  phase: string;
}

export function ComingSoonPage({ title, phase }: ComingSoonPageProps) {
  return (
    <Card elevation={0} className="border border-slate-200 rounded-2xl">
      <CardContent className="py-12 text-center">
        <Stack spacing={1.5} alignItems="center">
          <Box className="w-12 h-12 rounded-2xl bg-amber-50 text-amber-600 flex items-center justify-center">
            <ConstructionRoundedIcon />
          </Box>
          <Typography variant="h6" fontWeight={700}>
            {title}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Phân hệ này đã sẵn sàng cấu trúc bảng trong Database và sẽ được triển khai giao diện chi tiết ở {phase}.
          </Typography>
        </Stack>
      </CardContent>
    </Card>
  );
}
