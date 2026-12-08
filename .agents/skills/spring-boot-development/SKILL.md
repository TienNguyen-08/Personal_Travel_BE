---
name: spring-boot-development
description: Triển khai hành vi Spring Boot Java backend cho BE task đã chọn theo kiến trúc và quy ước API của repository.
---

# Phát triển Spring Boot

Đọc `docs/BE_JAVA_MASTER_PLAN.md`, `docs/PROJECT_CONTEXT.md` và ADR liên quan. Controller dùng DTO request/response với Bean Validation và lỗi RFC 9457. Dùng constructor injection, transaction ở application service, repository do module sở hữu và truy cập có owner scope. Theo baseline Spring MVC/JPA đồng bộ; gọi provider bên ngoài ngoài giao dịch DB. Schema đổi qua Flyway với `ddl-auto=validate`. Thêm test tập trung, chạy `bash scripts/quality_gate.sh` và ghi kết quả thực tế trong file review. BE-001 đã chọn phiên bản Spring Boot/Gradle cụ thể.
