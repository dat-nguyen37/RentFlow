# RentFlow — Nền tảng Quản lý & Cho thuê Nhà trọ (Multi-tenant SaaS)

Hệ thống quản lý trọn vẹn vòng đời vận hành nhà trọ và căn hộ dịch vụ: từ đăng tin tìm khách công khai, đặt lịch xem/cọc giữ phòng, ký hợp đồng điện tử & bàn giao tài sản, chốt điện nước hằng tháng, thu tiền qua VietQR đến thanh lý hoàn cọc và báo cáo thu chi.

## 1. Tech Stack

- **Backend (`backend/`):** Java 21, Spring Boot 3.4+, Spring Security (JWT), Spring Data JPA, MapStruct, Flyway, PostgreSQL 16, Redis 7, MinIO (S3 SDK v2), OpenPDF (PDF + VietQR), Spring Scheduler & Events (`@Async`), JavaMailSender (Mailpit), Micrometer + Prometheus + Loki Logback Appender.
- **Frontend (`frontend/`):** React 19, Vite, TypeScript (Strict), Tailwind CSS, Material-UI (MUI), TanStack Query v5, Zustand, Formik + Yup, `react-signature-canvas`, Recharts.
- **Infrastructure & Observability:** Docker & Docker Compose (`postgres`, `minio`, `redis`, `mailpit`, `prometheus`, `loki`, `grafana`).

## 2. Ba phân hệ người dùng thực tế

1. **Public Marketplace (`/`, `/rooms/:id`):** Khách tìm trọ xem danh sách phòng trống công khai, lọc theo khu vực/giá/tiện ích, đặt lịch hẹn xem phòng hoặc đặt cọc giữ chỗ.
2. **Landlord & Manager Portal (`/manage/*`):** Chủ trọ và Quản lý khu vận hành tòa nhà, phòng, tài sản phòng, khách ở cùng, hợp đồng (ký điện tử & thanh lý), chốt điện nước kèm ảnh công tơ, xuất phiếu thu VietQR, ghi nhận thu/chi vận hành và xử lý sự cố.
3. **Tenant Portal (`/tenant/*` - Mobile-first):** Khách đang thuê xem hợp đồng PDF, đối chiếu ảnh công tơ điện nước hằng tháng, quét mã VietQR thanh toán và gửi yêu cầu sửa chữa.

## 3. Khởi chạy Local

```bash
docker-compose up -d
cd backend && ./mvnw spring-boot:run
cd frontend && npm install && npm run dev
```

## 4. Tích hợp SePay Webhook (Tự động gạch nợ VietQR)

- **Endpoint nhận Webhook:** `POST /api/v1/public/webhooks/sepay`
- **Xác thực:** Header `Authorization: Apikey <SEPAY_WEBHOOK_API_KEY>` (mặc định dev: `rentflow-dev-sepay-key`, cấu hình qua biến môi trường `SEPAY_WEBHOOK_API_KEY` và `SEPAY_ENABLED`).
- **Cơ chế đối soát:** Tự động tách mã hóa đơn (`INV-YYYYMM-XXXX`) từ nội dung chuyển khoản, chống trùng bằng Redis distributed lock + `transaction_ref`, cập nhật trạng thái `PARTIALLY_PAID` / `PAID` (Optimistic Locking `@Version`) và bắn thông báo cho cả Chủ trọ lẫn Khách thuê.
- **Test nhanh ở môi trường Local:** Mở chi tiết hóa đơn trên trang Quản lý và bấm nút **"Giả lập tiền về tự động (SePay)"** (gọi `POST /api/v1/manage/invoices/{invoiceId}/payments/simulate-sepay`).
