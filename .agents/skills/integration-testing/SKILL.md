---
name: integration-testing
description: Kiểm chứng hợp đồng DB, HTTP, bảo mật và đồng thời của Java backend qua ranh giới hạ tầng thực.
---

# Kiểm thử tích hợp

Chọn lát cắt test nhỏ nhất chạm ranh giới thật. Dùng Testcontainers PostgreSQL/PostGIS cho migration, SQL không gian, constraint và giao dịch. Dùng Spring MVC/security test cho 401, cách ly owner, CSRF/session, validation và Problem Details. Test revision cũ/rollback bằng các giao dịch độc lập; một transaction test duy nhất không đủ cho đồng thời. Kiểm tra số truy vấn khi thay đổi cách tải itinerary. Dùng credential và fixture giả. Chạy suite phù hợp, giữ kết quả lỗi thực tế trong bằng chứng và file review task.
