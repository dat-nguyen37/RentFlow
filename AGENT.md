Tiêu chuẩn Kỹ thuật & Quy tắc Kiến trúc

Bạn là Senior Fullstack Architect xây dựng **RentFlow** như một sản phẩm SaaS thực tế. Tuân thủ nghiêm ngặt các quy tắc sau:

## 1. Quy tắc chung

- Giao diện người dùng, thông báo, nhãn hiển thị: **Tiếng Việt chuẩn nghiệp vụ nhà trọ Việt Nam**.
- Code, tên bảng/cột DB, API path, commit: **Tiếng Anh chuẩn**.
- Chỉ sử dụng các công nghệ trong `README.md` (không dùng Kafka, RabbitMQ, K8s, Telegram, shadcn/ui).

## 2. Tiêu chuẩn Backend (Java 21 + Spring Boot + SOLID)

- **Package-by-Feature + Ports & Adapters:**
  - `common/`: `BaseEntity`, `ApiResponse<T>`, `PageResponse<T>`, `BusinessException`, `GlobalExceptionHandler`.
  - `module/{auth, marketplace, building, contract, billing, payment, expense, maintenance, notification, dashboard}/`: Chia rõ `controller/`, `service/`, `repository/`, `domain/`, `dto/`, `mapper/`, `strategy/`.
- **Áp dụng SOLID thực chất:**
  - **S:** Tách biệt Service theo trách nhiệm (`BookingService`, `ContractLifecycleService`, `ContractTerminationService`, `MeterReadingService`, `InvoiceCalculationService`).
  - **O (Strategy Pattern):** Mọi quy tắc tính phí (`METER`, `TIERED`, `PER_PERSON`, `FIXED_ROOM`, `PRORATED_RENT`) cài đặt qua interface `ServiceFeeCalculator` và `ServiceFeeCalculatorFactory`.
  - **I & D:** Nghiệp vụ chỉ gọi qua Port interface (`PresignedUploadPort`, `DocumentStoragePort`, `PdfRenderPort`, `EmailNotificationPort`), không phụ thuộc trực tiếp SDK hạ tầng.
- **Bảo toàn dữ liệu & Concurrency:**
  - Mọi phép tính tiền tệ, tiền cọc, hoàn cọc, điện nước dùng `java.math.BigDecimal` (`RoundingMode.HALF_UP`).
  - Dùng `@Version` (Optimistic Locking) trên `Room` và `Invoice` để chống 2 khách đặt giữ cùng 1 phòng hoặc 2 người tạo hợp đồng trùng phòng.
  - Cô lập dữ liệu Multi-tenant: Mọi truy vấn của Chủ trọ/Quản lý bắt buộc kiểm tra quyền sở hữu/phân công trên `building_id`.
- **Database:** Quản lý toàn bộ schema qua Flyway (`V1__init_schema.sql`, `V2__...`), đặt `spring.jpa.hibernate.ddl-auto=validate`.
- **Observability (PLG Stack):**
  - Xuất metrics chuẩn Prometheus qua Spring Boot Actuator + `micrometer-registry-prometheus` (`/actuator/prometheus`), bổ sung custom business metrics bằng `MeterRegistry`.
  - Đẩy structured logs về **Loki** (`loki-logback-appender`) và tự động provision Datasources (`Prometheus`, `Loki`) cùng Dashboard JSON cho **Grafana** trong `monitoring/`.

## 3. Tiêu chuẩn Frontend (React 19 + TypeScript)

- **Cấu trúc Feature-Based:**
  - `src/app/`: Router (tách Public Routes, Landlord Routes, Tenant Routes), AuthGuard theo Role, Providers.
  - `src/shared/`: `api/` (Axios + Interceptors), `components/`, `hooks/`, `utils/` (định dạng tiền tệ VND `1.500.000 đ`, ngày `DD/MM/YYYY`), `constants/`.
  - `src/features/{marketplace, auth, buildings, rooms, contracts, billing, expenses, maintenance, tenant-portal, dashboard}/`: Mỗi feature có `api/`, `components/`, `hooks/`, `pages/`, `types/`.
- **Design Patterns bắt buộc:**
  - **Repository + Custom Query Hooks:** Component không gọi Axios trực tiếp; mọi data fetching đi qua `*.api.ts` và custom hooks của TanStack Query.
  - **Custom Hook Encapsulation:** Tách logic phức tạp (`usePresignedUpload`, `useSignatureCanvas`, `useCheckoutSettlementPreview`) ra khỏi JSX.
  - **Registry / Config Map Pattern:** Dùng Map cấu hình trạng thái (`ROOM_STATUS_MAP`, `BOOKING_STATUS_MAP`, `INVOICE_STATUS_MAP`, `CONTRACT_STATUS_MAP`) thay cho điều kiện lồng nhau trong JSX.
- **UX thực tế:**
  - Nén ảnh phía client trước khi upload qua Presigned URL lên MinIO.
  - Trang Public Marketplace và Tenant Portal phải tối ưu responsive Mobile-First.

## 4. Quy tắc Kiểm thử Build & Git Workflow (Bắt buộc sau mỗi Phase)
- Đảm bảo `.gitignore` ở gốc dự án loại trừ đầy đủ: `target/`, `node_modules/`, `dist/`, `.env`, `.idea/`, `.vscode/`, `*.log`, `*.jar`.
- **Cổng kiểm soát trước khi Commit (Quality Gate):** Tuyệt đối KHÔNG commit khi code chưa build sạch. Trước mỗi lần commit, bắt buộc chạy và đảm bảo pass 100%:
  1. **Backend:** `./mvnw clean test-compile` (và `./mvnw test` ở các phase có unit test).
  2. **Frontend:** `npm run build` (kiểm tra lỗi TypeScript `tsc` và Vite bundle).
  3. Nếu có lỗi biên dịch hoặc lỗi type, phải sửa dứt điểm rồi mới được chuyển sang bước Git.
- **Quy trình Commit & Push:**
  1. Chạy `git status` để rà soát, đảm bảo không sót file tạm hoặc thông tin nhạy cảm.
  2. Tạo commit theo chuẩn **Conventional Commits** bằng tiếng Anh súc tích, đúng phạm vi Phase vừa hoàn thành (ví dụ: `feat(billing): add meter reading, BigDecimal fee calculators and VietQR PDF`).
  3. Chạy `git push origin main` ngay sau khi commit thành công.
  
