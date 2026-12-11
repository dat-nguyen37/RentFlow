# ROADMAP.md — Lộ trình Xây dựng Sản phẩm Thực tế (6 Phases)

## Phase 1: Hạ tầng, Database & Xác thực Multi-tenant

- [x] Dựng `docker-compose.yml` (`postgres:16-alpine`, `minio/minio`, `redis:7-alpine`, `axllent/mailpit`).
- [x] Khởi tạo Backend Spring Boot 3 (Java 21) chuẩn SOLID + Flyway `V1__init_schema.sql` đầy đủ các bảng: `users`, `buildings`, `building_staff`, `rooms`, `room_assets`, `room_bookings`, `contracts`, `contract_members`, `service_configs`, `meter_readings`, `invoices`, `invoice_items`, `payment_transactions`, `building_expenses`, `maintenance_tickets`, `in_app_notifications`.
- [x] Xây dựng module `auth`: Đăng ký Chủ trọ, Đăng nhập JWT, phân quyền 3 vai trò (`OWNER`, `MANAGER`, `TENANT`).
- [x] Khởi tạo Frontend React 19 + TypeScript + Vite + Tailwind + MUI + TanStack Query, phân tách 3 layout: Public, Landlord Portal và Tenant Portal.

## Phase 2: Quản lý Khu trọ, Phòng, Tài sản phòng & Bảng giá dịch vụ

- [x] Backend & Frontend quản lý Khu trọ (kèm thông tin tài khoản ngân hàng tạo VietQR), phân quyền Quản lý khu.
- [x] Quản lý Phòng trọ: Sơ đồ phòng trực quan, danh mục tài sản bàn giao trong phòng (`room_assets`), upload bộ ảnh phòng lên MinIO qua Presigned URL và bật/tắt đăng tin công khai (`is_listed`).
- [x] Cấu hình Bảng giá dịch vụ linh hoạt theo từng khu (điện bậc thang, đồng hồ, đầu người, cố định).

## Phase 3: Trang Công khai Tìm trọ & Đặt lịch xem / Cọc giữ phòng

- [ ] Public Marketplace (Frontend): Trang tìm phòng cho khách vãng lai (lọc theo khu vực, giá, diện tích, tiện ích), trang chi tiết phòng với thư viện ảnh thật.
- [ ] Luồng Đặt lịch xem phòng (`VIEWING`) và Đặt cọc giữ chỗ (`HOLD_DEPOSIT`) có Optimistic Locking (`@Version`) / Redis Lock chống đặt trùng phòng.
- [ ] Cron Job tự động giải phóng phòng khi đơn giữ chỗ quá hạn (`hold_expires_at`).
- [ ] Màn hình quản lý yêu cầu xem/đặt phòng cho Chủ trọ (xác nhận lịch hẹn, xác nhận nhận cọc giữ chỗ).

## Phase 4: Hợp đồng điện tử, Ký tay Canvas & Thanh lý hoàn cọc

- [ ] Lập hợp đồng từ phòng trống hoặc chuyển đổi từ đơn Đặt giữ chỗ (tự động trừ cọc giữ chỗ đã đóng), quản lý danh sách thành viên ở cùng & ảnh CCCD trên MinIO.
- [ ] Ký hợp đồng điện tử trên trình duyệt (`react-signature-canvas`) cho Chủ trọ & Khách thuê $\rightarrow$ OpenPDF ghép 2 chữ ký vào file PDF hợp đồng + lưu vết IP/thời gian ký + gửi Email bản sao.
- [ ] Luồng Thanh lý hợp đồng: Chốt chỉ số điện nước lẻ ngày, đối chiếu tài sản phòng (khấu trừ hư hỏng nếu có), tính tiền cọc hoàn trả và xuất biên bản thanh lý PDF.

## Phase 5: Chốt điện nước, Hóa đơn VietQR & Quản lý Thu - Chi

- [ ] Chốt chỉ số điện nước hằng tháng (bắt buộc ảnh công tơ qua Presigned URL, chặn số mới < số cũ).
- [ ] Tính hóa đơn hàng loạt bằng `BigDecimal` + Strategy Pattern (hỗ trợ tiền phòng lẻ ngày, cộng/trừ khoản phát sinh đột xuất, lưu snapshot đơn giá).
- [ ] Phát hành hóa đơn (`InvoiceIssuedEvent` `@Async`): Tạo phiếu thu PDF tích hợp mã VietQR động + gửi Email & thông báo In-App.
- [ ] Ghi nhận thanh toán (toàn phần / từng phần) và quản lý Chi phí vận hành khu trọ (`building_expenses`).

## Phase 6: Tenant Portal, Báo cáo Lợi nhuận & Tự động hóa

- [ ] Tenant Portal (Mobile-first): Khách thuê đăng nhập xem hợp đồng, hóa đơn, ảnh chụp công tơ, quét VietQR đóng tiền và gửi/theo dõi yêu cầu sửa chữa (`maintenance_tickets`).
- [ ] Dashboard Chủ trọ: Biểu đồ Doanh thu – Chi phí – Lợi nhuận ròng theo tháng (Recharts), thống kê công nợ và tỷ lệ lấp đầy.
- [ ] Cron Job hằng ngày: Nhắc lịch đóng tiền trước hạn 3 ngày, cảnh báo quá hạn và nhắc hợp đồng sắp hết hạn trước 30 ngày (dùng Redis Lock chống gửi trùng email).
- [ ] Viết Unit Test (JUnit 5 + Mockito) cho các `ServiceFeeCalculator`, luồng đặt giữ chỗ đồng thời và thanh lý hợp đồng.
