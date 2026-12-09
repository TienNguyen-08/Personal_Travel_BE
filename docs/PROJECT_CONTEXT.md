# Bối cảnh dự án

## Nguồn thông tin chính

- [Kế hoạch tổng thể Java backend](BE_JAVA_MASTER_PLAN.md): phạm vi sản phẩm, kiến trúc, API, dữ liệu, gate nghiệm thu BE task và bằng chứng OJT.
- [Thứ tự triển khai Java](BE_JAVA_IMPLEMENTATION_TASKS.md): phụ thuộc và mốc.
- [Kế hoạch AI server](AI_SERVER_MASTER_PLAN.md): dịch vụ tương lai, tách biệt; không phải phụ thuộc runtime của Java MVP.
- [Quy trình agent](AGENT_WORKFLOWS.md): cách làm và kiểm chứng.

## Sản phẩm và ranh giới

Xây dựng Java backend độc lập để lập kế hoạch du lịch cá nhân. MVP cho phép xác thực, tạo/tìm place thủ công, lập trip và itinerary có thứ tự, phát hiện trùng lịch, xem thống kê trip. Ban đầu workspace có một người dùng nhưng dữ liệu vẫn phải giới hạn theo owner. Google Places và expense là phần mở rộng tùy chọn. Python/AI, video, embedding, tối ưu tuyến đường và ứng dụng di động được hoãn.

Java 21, Spring Boot 3.5.16, Spring MVC và Gradle Wrapper 8.14.6 được chốt trong [ADR 0001](../backend-java/docs/adr/0001-foundation-baseline.md). PostgreSQL 16/PostGIS, Flyway và Docker Compose theo [ADR 0002](../backend-java/docs/adr/0002-postgis-and-migrations.md). Testcontainers kiểm tra migration PostGIS trong `clean check`. [Xác thực bằng session](../backend-java/docs/adr/0003-session-authentication.md) đã được triển khai qua BE-101 (bảng user/bootstrap) và BE-102 (login/logout/me, CSRF/CORS); owner scope thuộc BE-103/104. Các module: `auth`, `place`, `trip`, `shared` và `expense` tùy chọn. [Kiến trúc/ERD dự kiến](../backend-java/docs/architecture.md) xác định quyền sở hữu và hợp đồng liên module; bảng place/trip chưa có migration.

## Bất biến quan trọng

- Yêu cầu xác thực và lọc owner cho mọi đọc/ghi tài nguyên được bảo vệ.
- Kiểm tra khoảng ngày trip, quyền sở hữu day/place và lịch theo múi giờ trip.
- Mọi ghi itinerary dùng cùng revision check; ghi cũ trả 409, ghi sai rollback.
- Archive place đã được itinerary tham chiếu; không xóa âm thầm lịch sử.
- Flyway quản lý schema, Hibernate dùng `ddl-auto=validate`; tìm kiếm bán kính PostGIS tính bằng mét.
- Không trả JPA entity trực tiếp qua API; lỗi dùng RFC 9457 Problem Details.

## Trạng thái hiện tại và bước tiếp theo

Xem [trạng thái task](../.agent-state/tasks.json) để biết task đã hoàn tất. Phase 0 gồm BE-001/002/003/004/005/030 đã qua. BE-101/102 thêm bootstrap user và API xác thực theo session; quality gate local qua, gồm Testcontainers PostGIS và test HTTP bảo mật. BE-103 là task kế tiếp; chưa có owner scope cho place/trip vì các module đó chưa triển khai. Chưa có bằng chứng CI hosted hoặc triển khai production.
