# DECISIONS.md — Quyết định Kiến trúc Sản phẩm

- **ADR-001 (Bổ sung Public Marketplace & Đặt giữ phòng):** Một phần mềm nhà trọ thực tế cần giải quyết cả khâu tìm khách lấp phòng trống. Việc thêm trang tìm phòng công khai, hẹn lịch xem và đặt cọc giữ chỗ tạo thành quy trình khép kín từ lúc khách tìm phòng đến khi vào ở.
- **ADR-002 (Quản lý Tài sản phòng & Biên bản thanh lý):** Tranh chấp phổ biến nhất khi trả phòng là hư hỏng đồ đạc và tính tiền điện nước lẻ ngày. Hệ thống lưu danh mục tài sản bàn giao theo từng phòng (`room_assets`) và hỗ trợ tất toán hoàn cọc rõ ràng khi thanh lý hợp đồng.
- **ADR-003 (Quản lý Thu - Chi vận hành):** Ngoài tiền thu từ hóa đơn khách thuê, chủ trọ cần ghi nhận chi phí vận hành tòa nhà (`building_expenses`: sửa chữa, trả tiền điện/nước tổng, internet tổng) để báo cáo phản ánh đúng lợi nhuận thực tế.
- **ADR-004 (Modular Monolith + MinIO + Redis):** Giữ kiến trúc gọn nhẹ chạy trọn gói bằng Docker Compose, đảm bảo ACID transaction cho các nghiệp vụ tài chính và tránh over-engineering.
