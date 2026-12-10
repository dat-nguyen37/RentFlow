# ARCHITECTURE_PATTERNS.md — Thiết kế SOLID & Luồng Nghiệp vụ Thực tế

## 1. Vòng đời Phòng & Hợp đồng (State Machine)
- **Trạng thái phòng (`RoomStatus`):**
  - `AVAILABLE`: Đang trống, có thể bật `is_listed = true` để hiển thị lên trang tìm trọ công khai.
  - `HOLDING`: Đã có khách đặt cọc giữ chỗ (`HOLD_DEPOSIT`), tạm ẩn/khóa đặt chỗ trên trang công khai trong thời hạn giữ chỗ.
  - `OCCUPIED`: Đã ký hợp đồng hiệu lực (`ACTIVE`).
  - `MAINTENANCE`: Đang sửa chữa, tạm ngừng cho thuê.
- **Chuyển đổi liền mạch từ Đặt giữ chỗ sang Hợp đồng:**
  - Khi chủ trọ bấm "Lập hợp đồng" từ một `room_bookings` ở trạng thái `CONFIRMED` (`HOLD_DEPOSIT`), hệ thống tự động điền thông tin khách, tính khoản tiền cọc còn phải đóng = `deposit_amount - hold_deposit_paid`, và chuyển trạng thái booking sang `CONVERTED_TO_CONTRACT`.

## 2. Thiết kế SOLID trên Backend
- **Strategy Pattern (`ServiceFeeCalculator`):**
  - Tách độc lập cách tính tiền theo đồng hồ, điện bậc thang (đọc JSONB `tier_rules`), đầu người (đếm số thành viên đang ở trong `contract_members`), cố định theo phòng và tiền phòng lẻ ngày khi khách vào giữa tháng.
- **Snapshot Pattern (`invoice_items`):**
  - Lưu cứng `unit_price_snapshot` tại thời điểm lập hóa đơn để lịch sử tài chính không bị biến động khi chủ trọ điều chỉnh giá dịch vụ về sau.
- **Observer / Event-Driven (`Spring ApplicationEvent`):**
  - `ContractSignedEvent` $\rightarrow$ Render PDF hợp đồng có 2 chữ ký + lưu MinIO + gửi Email bản sao hợp đồng cho khách thuê.
  - `InvoiceIssuedEvent` $\rightarrow$ Render phiếu báo tiền PDF có mã VietQR + lưu MinIO + gửi Email & thông báo In-App cho khách thuê.

## 3. Thiết kế Frontend
- **Repository Layer + TanStack Query:** Quản lý cache invalidate thông minh (ví dụ: sau khi duyệt hóa đơn hoặc xác nhận thanh toán tự động invalidate `['invoices']` và `['dashboard-summary']`).
- **Compound Components:** Xây dựng `DataTableLayout`, `ConfirmActionModal`, `DocumentPdfViewer` tái sử dụng đồng bộ toàn hệ thống.