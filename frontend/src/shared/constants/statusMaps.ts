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

export const BOOKING_STATUS_MAP: Record<string, StatusMeta> = {
  PENDING: { label: 'Chờ xác nhận', color: 'warning' },
  CONFIRMED: { label: 'Đã xác nhận', color: 'info' },
  CANCELLED: { label: 'Đã hủy', color: 'default' },
  EXPIRED: { label: 'Hết hạn giữ chỗ', color: 'error' },
  CONVERTED_TO_CONTRACT: { label: 'Đã lập hợp đồng', color: 'success' },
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

export const USER_ROLE_LABELS: Record<string, string> = {
  OWNER: 'Chủ trọ',
  MANAGER: 'Quản lý khu',
  TENANT: 'Khách thuê',
};
