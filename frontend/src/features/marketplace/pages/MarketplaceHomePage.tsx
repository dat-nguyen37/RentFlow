import ApartmentRoundedIcon from '@mui/icons-material/ApartmentRounded';
import FilterAltOffRoundedIcon from '@mui/icons-material/FilterAltOffRounded';
import LocationOnRoundedIcon from '@mui/icons-material/LocationOnRounded';
import PeopleAltRoundedIcon from '@mui/icons-material/PeopleAltRounded';
import PhotoCameraRoundedIcon from '@mui/icons-material/PhotoCameraRounded';
import SearchRoundedIcon from '@mui/icons-material/SearchRounded';
import SquareFootRoundedIcon from '@mui/icons-material/SquareFootRounded';
import {
  Alert,
  Box,
  Button,
  Card,
  CardActionArea,
  CardContent,
  Chip,
  CircularProgress,
  Container,
  Grid2 as Grid,
  InputAdornment,
  MenuItem,
  Pagination,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useMemo, useState } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import {
  usePublicFiltersQuery,
  usePublicRoomsQuery,
} from '@/features/marketplace/hooks/useMarketplace';
import type { PublicSearchParams } from '@/features/marketplace/types/marketplace.types';
import { extractApiErrorMessage } from '@/shared/api/axiosClient';
import { ROOM_AMENITY_SUGGESTIONS, ROOM_STATUS_MAP } from '@/shared/constants/statusMaps';
import { formatVnd } from '@/shared/utils/format';

const PRICE_RANGES: Array<{ label: string; min?: number; max?: number }> = [
  { label: 'Tất cả mức giá' },
  { label: 'Dưới 2,5 triệu', max: 2_500_000 },
  { label: '2,5 – 4 triệu', min: 2_500_000, max: 4_000_000 },
  { label: '4 – 6 triệu', min: 4_000_000, max: 6_000_000 },
  { label: 'Trên 6 triệu', min: 6_000_000 },
];

const AREA_OPTIONS: Array<{ label: string; minArea?: number }> = [
  { label: 'Mọi diện tích' },
  { label: 'Từ 15 m²', minArea: 15 },
  { label: 'Từ 20 m²', minArea: 20 },
  { label: 'Từ 25 m²', minArea: 25 },
  { label: 'Từ 35 m²', minArea: 35 },
];

export function MarketplaceHomePage() {
  const [keywordInput, setKeywordInput] = useState('');
  const [keyword, setKeyword] = useState('');
  const [city, setCity] = useState('');
  const [district, setDistrict] = useState('');
  const [priceRangeIdx, setPriceRangeIdx] = useState(0);
  const [minArea, setMinArea] = useState<number | undefined>(undefined);
  const [selectedAmenities, setSelectedAmenities] = useState<string[]>([]);
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(6);

  const { data: filterOptions } = usePublicFiltersQuery();

  const districtOptions = useMemo(() => {
    if (!filterOptions || !city) return [];
    return filterOptions.districtsByCity[city] ?? [];
  }, [city, filterOptions]);

  const searchParams: PublicSearchParams = useMemo(() => {
    const priceRange = PRICE_RANGES[priceRangeIdx] ?? PRICE_RANGES[0];
    return {
      keyword: keyword.trim() || undefined,
      city: city || undefined,
      district: district || undefined,
      minRent: priceRange.min,
      maxRent: priceRange.max,
      minArea,
      amenities: selectedAmenities.length > 0 ? selectedAmenities : undefined,
      page,
      size: pageSize,
    };
  }, [city, district, keyword, minArea, page, pageSize, priceRangeIdx, selectedAmenities]);

  const { data: pageData, isLoading, error } = usePublicRoomsQuery(searchParams);

  const handleToggleAmenity = (amenity: string) => {
    setPage(0);
    setSelectedAmenities((prev) =>
      prev.includes(amenity) ? prev.filter((item) => item !== amenity) : [...prev, amenity],
    );
  };

  const handleResetFilters = () => {
    setKeywordInput('');
    setKeyword('');
    setCity('');
    setDistrict('');
    setPriceRangeIdx(0);
    setMinArea(undefined);
    setSelectedAmenities([]);
    setPage(0);
  };

  const hasActiveFilters = Boolean(
    keyword || city || district || priceRangeIdx > 0 || minArea || selectedAmenities.length > 0,
  );

  return (
    <Box>
      {/* Hero + Search Header */}
      <Box className="rf-hero-mesh relative overflow-hidden text-white py-12 sm:py-16">
        <Box
          className="rf-float-orb pointer-events-none absolute -top-20 -right-16 w-80 h-80 rounded-full"
          sx={{ background: 'radial-gradient(circle, rgba(255,255,255,0.18) 0%, transparent 70%)' }}
        />
        <Box
          className="rf-float-orb-delayed pointer-events-none absolute -bottom-24 left-1/4 w-96 h-96 rounded-full"
          sx={{ background: 'radial-gradient(circle, rgba(52,211,153,0.22) 0%, transparent 70%)' }}
        />
        <Container maxWidth="lg" className="relative z-10">
          <Stack spacing={2.5} maxWidth={780}>
            <Chip
              label="Tìm phòng trọ & Căn hộ dịch vụ minh bạch"
              sx={{
                alignSelf: 'flex-start',
                bgcolor: 'rgba(255,255,255,0.16)',
                color: 'white',
                fontWeight: 600,
              }}
            />
            <Typography
              variant="h3"
              fontWeight={800}
              sx={{ fontSize: { xs: '1.65rem', sm: '2.4rem' }, lineHeight: 1.2 }}
            >
              Tìm phòng thật, giá điện nước rõ ràng, đặt xem hoặc giữ chỗ ngay
            </Typography>
            <Typography variant="body1" sx={{ color: 'rgba(255,255,255,0.9)' }}>
              Mọi phòng đăng trên RentFlow đều hiển thị ảnh thực tế, danh mục tài sản bàn giao và bảng giá
              dịch vụ trực tiếp từ Chủ trọ.
            </Typography>

            <Box
              component="form"
              onSubmit={(e) => {
                e.preventDefault();
                setPage(0);
                setKeyword(keywordInput);
              }}
              className="mt-2 bg-white p-2 rounded-2xl shadow-lg flex flex-col sm:flex-row gap-2"
            >
              <TextField
                fullWidth
                size="small"
                placeholder="Tìm theo quận, tên đường, tên khu trọ hoặc mã phòng..."
                value={keywordInput}
                onChange={(e) => setKeywordInput(e.target.value)}
                slotProps={{
                  input: {
                    startAdornment: (
                      <InputAdornment position="start">
                        <SearchRoundedIcon color="action" />
                      </InputAdornment>
                    ),
                  },
                }}
                sx={{ '& fieldset': { border: 'none' } }}
              />
              <Button
                type="submit"
                variant="contained"
                size="medium"
                sx={{ px: 3.5, borderRadius: 2.5, whiteSpace: 'nowrap' }}
              >
                Tìm phòng
              </Button>
            </Box>
          </Stack>
        </Container>
      </Box>

      {/* Filters & Listings */}
      <Container maxWidth="lg" className="py-6 sm:py-8">
        <Card variant="outlined" sx={{ borderRadius: 3, p: { xs: 2, sm: 2.5 }, mb: 3 }}>
          <Stack spacing={2}>
            <Grid container spacing={1.5}>
              <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                <TextField
                  select
                  size="small"
                  label="Tỉnh / Thành phố"
                  value={city}
                  onChange={(e) => {
                    setCity(e.target.value);
                    setDistrict('');
                    setPage(0);
                  }}
                  fullWidth
                >
                  <MenuItem value="">Tất cả thành phố</MenuItem>
                  {(filterOptions?.cities ?? []).map((item) => (
                    <MenuItem key={item} value={item}>
                      {item}
                    </MenuItem>
                  ))}
                </TextField>
              </Grid>

              <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                <TextField
                  select
                  size="small"
                  label="Quận / Huyện"
                  value={district}
                  disabled={!city}
                  onChange={(e) => {
                    setDistrict(e.target.value);
                    setPage(0);
                  }}
                  fullWidth
                >
                  <MenuItem value="">Tất cả quận/huyện</MenuItem>
                  {districtOptions.map((item) => (
                    <MenuItem key={item} value={item}>
                      {item}
                    </MenuItem>
                  ))}
                </TextField>
              </Grid>

              <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                <TextField
                  select
                  size="small"
                  label="Mức giá thuê"
                  value={priceRangeIdx}
                  onChange={(e) => {
                    setPriceRangeIdx(Number(e.target.value));
                    setPage(0);
                  }}
                  fullWidth
                >
                  {PRICE_RANGES.map((range, idx) => (
                    <MenuItem key={range.label} value={idx}>
                      {range.label}
                    </MenuItem>
                  ))}
                </TextField>
              </Grid>

              <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                <TextField
                  select
                  size="small"
                  label="Diện tích"
                  value={minArea ?? ''}
                  onChange={(e) => {
                    setMinArea(e.target.value === '' ? undefined : Number(e.target.value));
                    setPage(0);
                  }}
                  fullWidth
                >
                  {AREA_OPTIONS.map((opt) => (
                    <MenuItem key={opt.label} value={opt.minArea ?? ''}>
                      {opt.label}
                    </MenuItem>
                  ))}
                </TextField>
              </Grid>
            </Grid>

            <Box>
              <Stack
                direction="row"
                justifyContent="space-between"
                alignItems="center"
                sx={{ mb: 1 }}
              >
                <Typography variant="caption" fontWeight={600} color="text.secondary">
                  Lọc nhanh theo tiện ích:
                </Typography>
                {hasActiveFilters && (
                  <Button
                    size="small"
                    color="inherit"
                    startIcon={<FilterAltOffRoundedIcon fontSize="small" />}
                    onClick={handleResetFilters}
                  >
                    Xóa bộ lọc
                  </Button>
                )}
              </Stack>
              <Stack direction="row" spacing={0.75} flexWrap="wrap" useFlexGap>
                {ROOM_AMENITY_SUGGESTIONS.slice(0, 10).map((amenity) => {
                  const selected = selectedAmenities.includes(amenity);
                  return (
                    <Chip
                      key={amenity}
                      label={amenity}
                      size="small"
                      clickable
                      color={selected ? 'primary' : 'default'}
                      variant={selected ? 'filled' : 'outlined'}
                      onClick={() => handleToggleAmenity(amenity)}
                    />
                  );
                })}
              </Stack>
            </Box>
          </Stack>
        </Card>

        <Stack
          direction={{ xs: 'column', sm: 'row' }}
          justifyContent="space-between"
          alignItems={{ xs: 'flex-start', sm: 'center' }}
          spacing={1.5}
          sx={{ mb: 2 }}
        >
          <Typography variant="subtitle1" fontWeight={700}>
            {pageData ? `${pageData.totalElements} phòng đang mở cho thuê` : 'Danh sách phòng trọ'}
          </Typography>
          <TextField
            select
            size="small"
            label="Hiển thị"
            value={pageSize}
            onChange={(e) => {
              setPageSize(Number(e.target.value));
              setPage(0);
            }}
            sx={{ minWidth: 140, bgcolor: 'white' }}
          >
            <MenuItem value={6}>6 phòng / trang</MenuItem>
            <MenuItem value={12}>12 phòng / trang</MenuItem>
            <MenuItem value={24}>24 phòng / trang</MenuItem>
          </TextField>
        </Stack>

        {error && (
          <Alert severity="error" sx={{ mb: 3 }}>
            {extractApiErrorMessage(error, 'Không thể tải danh sách phòng trọ')}
          </Alert>
        )}

        {isLoading ? (
          <Box className="py-16 flex justify-center">
            <CircularProgress />
          </Box>
        ) : !pageData || pageData.items.length === 0 ? (
          <Card variant="outlined" sx={{ borderRadius: 3, p: 5, textAlign: 'center' }}>
            <ApartmentRoundedIcon sx={{ fontSize: 52, color: 'text.disabled', mb: 1 }} />
            <Typography variant="h6" fontWeight={700} gutterBottom>
              Chưa tìm thấy phòng phù hợp
            </Typography>
            <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
              Thử mở rộng khu vực, khoảng giá hoặc xóa bớt bộ lọc tiện ích để xem thêm phòng trống.
            </Typography>
            {hasActiveFilters && (
              <Button variant="outlined" onClick={handleResetFilters}>
                Xem tất cả phòng
              </Button>
            )}
          </Card>
        ) : (
          <>
            <Grid container spacing={2.5}>
              {pageData.items.map((room, index) => {
                const statusMeta = ROOM_STATUS_MAP[room.status];
                const coverPhoto = room.photos[0];
                const title = room.listingTitle || `${room.buildingName} — Phòng ${room.roomNumber}`;

                return (
                  <Grid
                    size={{ xs: 12, sm: 6, md: 4 }}
                    key={room.id}
                    className="rf-stagger-item"
                    style={{ animationDelay: `${Math.min(index * 55, 420)}ms` }}
                  >
                    <Card
                      variant="outlined"
                      className="rf-card-interactive"
                      sx={{
                        borderRadius: 3.5,
                        height: '100%',
                        overflow: 'hidden',
                        display: 'flex',
                        flexDirection: 'column',
                      }}
                    >
                      <CardActionArea
                        component={RouterLink}
                        to={`/rooms/${room.id}`}
                        sx={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'stretch' }}
                      >
                        <Box className="relative bg-slate-200 overflow-hidden" sx={{ height: 204 }}>
                          {coverPhoto ? (
                            <Box
                              component="img"
                              src={coverPhoto}
                              alt={title}
                              className="rf-img-zoom"
                              sx={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }}
                            />
                          ) : (
                            <Box className="w-full h-full flex flex-col items-center justify-center text-slate-400">
                              <ApartmentRoundedIcon sx={{ fontSize: 44 }} />
                              <Typography variant="caption">Chưa có ảnh phòng</Typography>
                            </Box>
                          )}

                          <Chip
                            size="small"
                            label={statusMeta?.label ?? room.status}
                            color={statusMeta?.color ?? 'default'}
                            sx={{ position: 'absolute', top: 10, left: 10, fontWeight: 600 }}
                          />

                          {room.photos.length > 0 && (
                            <Chip
                              size="small"
                              icon={<PhotoCameraRoundedIcon sx={{ fontSize: 14, color: 'white !important' }} />}
                              label={room.photos.length}
                              sx={{
                                position: 'absolute',
                                bottom: 10,
                                right: 10,
                                bgcolor: 'rgba(15,23,42,0.72)',
                                color: 'white',
                              }}
                            />
                          )}
                        </Box>

                        <CardContent sx={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
                          <Typography
                            variant="subtitle1"
                            fontWeight={700}
                            sx={{
                              display: '-webkit-box',
                              WebkitLineClamp: 2,
                              WebkitBoxOrient: 'vertical',
                              overflow: 'hidden',
                              minHeight: 46,
                            }}
                          >
                            {title}
                          </Typography>

                          <Stack direction="row" spacing={0.5} alignItems="center" sx={{ mt: 0.75 }}>
                            <LocationOnRoundedIcon sx={{ fontSize: 16, color: 'text.secondary' }} />
                            <Typography variant="caption" color="text.secondary" noWrap>
                              {[room.ward, room.district, room.city].filter(Boolean).join(', ')}
                            </Typography>
                          </Stack>

                          <Typography
                            variant="h6"
                            fontWeight={800}
                            color="primary.main"
                            sx={{ mt: 1.25 }}
                          >
                            {formatVnd(room.baseRent)}
                            <Typography component="span" variant="caption" color="text.secondary">
                              /tháng
                            </Typography>
                          </Typography>

                          <Stack direction="row" spacing={2} sx={{ mt: 1 }} color="text.secondary">
                            <Stack direction="row" spacing={0.4} alignItems="center">
                              <SquareFootRoundedIcon sx={{ fontSize: 16 }} />
                              <Typography variant="caption">{room.areaSqm} m²</Typography>
                            </Stack>
                            <Stack direction="row" spacing={0.4} alignItems="center">
                              <PeopleAltRoundedIcon sx={{ fontSize: 16 }} />
                              <Typography variant="caption">Tối đa {room.maxOccupants} người</Typography>
                            </Stack>
                            <Typography variant="caption">Tầng {room.floor}</Typography>
                          </Stack>

                          {room.amenities.length > 0 && (
                            <Stack direction="row" spacing={0.5} flexWrap="wrap" useFlexGap sx={{ mt: 1.5 }}>
                              {room.amenities.slice(0, 3).map((item) => (
                                <Chip key={item} label={item} size="small" variant="outlined" />
                              ))}
                              {room.amenities.length > 3 && (
                                <Chip
                                  label={`+${room.amenities.length - 3}`}
                                  size="small"
                                  variant="outlined"
                                />
                              )}
                            </Stack>
                          )}
                        </CardContent>
                      </CardActionArea>
                    </Card>
                  </Grid>
                );
              })}
            </Grid>

            {pageData.totalPages >= 1 && (
              <Stack
                direction={{ xs: 'column', sm: 'row' }}
                justifyContent="space-between"
                alignItems="center"
                spacing={2}
                className="mt-8 pt-4 border-t border-slate-200"
              >
                <Typography variant="caption" color="text.secondary">
                  Trang <strong>{page + 1}</strong> / {Math.max(pageData.totalPages, 1)} • Tổng{' '}
                  <strong>{pageData.totalElements}</strong> phòng
                </Typography>
                <Pagination
                  count={Math.max(pageData.totalPages, 1)}
                  page={page + 1}
                  color="primary"
                  shape="rounded"
                  onChange={(_e, value) => setPage(value - 1)}
                />
              </Stack>
            )}
          </>
        )}
      </Container>
    </Box>
  );
}
