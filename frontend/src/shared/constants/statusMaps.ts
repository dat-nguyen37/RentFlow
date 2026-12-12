export type StatusChipColor = 'default' | 'primary' | 'secondary' | 'error' | 'info' | 'success' | 'warning';

export interface StatusMeta {
  label: string;
  color: StatusChipColor;
}

export const ROOM_STATUS_MAP: Record<string, StatusMeta> = {
  AVAILABLE: { label: 'Còn trống', color: 'success' },
  HOLDING: { label: 'Đang giữ chỗ', color: 'warning' },
  OCCUPIED: { label: 'Đang thuê', color: 'primary' },
  MAINTENANCE: { label: 'Đang bảo trì', color: 'error' },
};

export const ASSET_CONDITION_MAP: Record<string, StatusMeta> = {
  NEW: { label: 'Mới 100%', color: 'success' },
  GOOD: { label: 'Tốt', color: 'info' },
  FAIR: { label: 'Bình thường', color: 'warning' },
  DAMAGED: { label: 'Hư hỏng', color: 'error' },
  MISSING: { label: 'Thất lạc', color: 'default' },
};

export const ASSET_CATEGORY_LABELS: Record<string, string> = {
  FURNITURE: 'Nội thất',
  APPLIANCE: 'Thiết bị điện',
  SANITARY: 'Thiết bị vệ sinh',
  SECURITY: 'Khóa & An ninh',
  OTHER: 'Khác',
};

export const SERVICE_TYPE_LABELS: Record<string, string> = {
  ELECTRICITY: 'Tiền điện',
  WATER: 'Tiền nước',
  INTERNET: 'Internet / Wi-Fi',
  PARKING: 'Gửi xe',
  TRASH: 'Vệ sinh / Rác',
  MANAGEMENT: 'Phí quản lý',
  OTHER: 'Dịch vụ khác',
};

export const PRICING_MODEL_LABELS: Record<string, string> = {
  METER: 'Theo công tơ (đồng hồ)',
  TIERED: 'Bậc thang lũy tiến',
  PER_PERSON: 'Theo đầu người',
  FIXED_ROOM: 'Cố định theo phòng',
  PRORATED_RENT: 'Chia lẻ theo ngày',
};

export const PRICING_MODEL_DEFAULT_UNITS: Record<string, string> = {
  METER: 'kWh',
  TIERED: 'kWh',
  PER_PERSON: 'người/tháng',
  FIXED_ROOM: 'phòng/tháng',
  PRORATED_RENT: 'ngày',
};

export const BOOKING_STATUS_MAP: Record<string, StatusMeta> = {
  PENDING: { label: 'Chờ xác nhận', color: 'warning' },
  CONFIRMED: { label: 'Đã xác nhận', color: 'info' },
  CANCELLED: { label: 'Đã hủy', color: 'default' },
  EXPIRED: { label: 'Hết hạn giữ chỗ', color: 'error' },
  CONVERTED_TO_CONTRACT: { label: 'Đã lập hợp đồng', color: 'success' },
};

export const BOOKING_TYPE_LABELS: Record<string, string> = {
  VIEWING: 'Đặt lịch xem phòng',
  HOLD_DEPOSIT: 'Đặt cọc giữ chỗ',
};

export const CONTRACT_STATUS_MAP: Record<string, StatusMeta> = {
  DRAFT: { label: 'Bản nháp', color: 'default' },
  PENDING_SIGNATURES: { label: 'Chờ ký điện tử', color: 'warning' },
  ACTIVE: { label: 'Đang hiệu lực', color: 'success' },
  EXPIRED: { label: 'Hết hạn', color: 'info' },
  TERMINATED: { label: 'Đã thanh lý', color: 'secondary' },
  CANCELLED: { label: 'Đã hủy', color: 'error' },
};

export const INVOICE_STATUS_MAP: Record<string, StatusMeta> = {
  DRAFT: { label: 'Nháp', color: 'default' },
  ISSUED: { label: 'Đã phát hành', color: 'info' },
  PARTIALLY_PAID: { label: 'Thanh toán một phần', color: 'warning' },
  PAID: { label: 'Đã thanh toán', color: 'success' },
  OVERDUE: { label: 'Quá hạn', color: 'error' },
  VOID: { label: 'Đã hủy bỏ', color: 'default' },
};

export const PAYMENT_METHOD_LABELS: Record<string, string> = {
  VIETQR: 'Quét mã VietQR',
  BANK_TRANSFER: 'Chuyển khoản ngân hàng',
  CASH: 'Tiền mặt',
  MOMO: 'Ví MoMo',
  OTHER: 'Khác',
};

export const EXPENSE_CATEGORY_LABELS: Record<string, string> = {
  ELECTRICITY_MAIN: 'Điện tổng tòa nhà',
  WATER_MAIN: 'Nước tổng tòa nhà',
  INTERNET_MAIN: 'Cước Internet tổng',
  REPAIR: 'Sửa chữa thiết bị',
  MAINTENANCE: 'Bảo trì định kỳ',
  CLEANING: 'Vệ sinh khu chung',
  STAFF_SALARY: 'Lương nhân sự / Quản lý',
  TAX_FEE: 'Thuế & Lệ phí',
  OTHER: 'Chi phí khác',
};

export const MAINTENANCE_STATUS_MAP: Record<string, StatusMeta> = {
  OPEN: { label: 'Mới tiếp nhận', color: 'error' },
  IN_PROGRESS: { label: 'Đang xử lý', color: 'warning' },
  RESOLVED: { label: 'Đã khắc phục', color: 'success' },
  CLOSED: { label: 'Đã đóng', color: 'default' },
  CANCELLED: { label: 'Đã hủy', color: 'default' },
};

export const MAINTENANCE_PRIORITY_MAP: Record<string, StatusMeta> = {
  LOW: { label: 'Thấp', color: 'default' },
  MEDIUM: { label: 'Trung bình', color: 'info' },
  HIGH: { label: 'Cao', color: 'warning' },
  URGENT: { label: 'Khẩn cấp', color: 'error' },
};

export const MAINTENANCE_CATEGORY_LABELS: Record<string, string> = {
  ELECTRICAL: 'Điện / Chiếu sáng',
  PLUMBING: 'Nước / Ống xả',
  APPLIANCE: 'Thiết bị (Máy lạnh, tủ lạnh...)',
  STRUCTURAL: 'Cửa / Tường / Thấm dột',
  INTERNET: 'Internet / Wi-Fi',
  OTHER: 'Sự cố khác',
};

export const USER_ROLE_LABELS: Record<string, string> = {
  OWNER: 'Chủ trọ',
  MANAGER: 'Quản lý khu',
  TENANT: 'Khách thuê',
};

export const VIETNAM_BANKS: Array<{ code: string; name: string }> = [
  { code: 'VCB', name: 'Vietcombank (VCB)' },
  { code: 'TCB', name: 'Techcombank (TCB)' },
  { code: 'MB', name: 'MB Bank (MB)' },
  { code: 'ACB', name: 'ACB' },
  { code: 'BIDV', name: 'BIDV' },
  { code: 'ICB', name: 'VietinBank (ICB)' },
  { code: 'VPB', name: 'VPBank (VPB)' },
  { code: 'TPB', name: 'TPBank (TPB)' },
  { code: 'STB', name: 'Sacombank (STB)' },
  { code: 'HDB', name: 'HDBank (HDB)' },
  { code: 'VIB', name: 'VIB' },
  { code: 'SHB', name: 'SHB' },
  { code: 'MSB', name: 'MSB' },
  { code: 'OCB', name: 'OCB' },
  { code: 'AGRIBANK', name: 'Agribank' },
];

export const ROOM_AMENITY_SUGGESTIONS: string[] = [
  'Máy lạnh',
  'Nóng lạnh',
  'Tủ lạnh',
  'Máy giặt',
  'Giường nệm',
  'Tủ quần áo',
  'Kệ bếp',
  'Ban công',
  'Cửa sổ lớn',
  'Khóa vân tay',
  'Thang máy',
  'Bãi xe rộng',
  'Wi-Fi riêng',
  'Gác lửng',
];
