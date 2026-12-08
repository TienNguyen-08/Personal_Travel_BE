---
name: security-review
description: Rà soát xác thực, phân quyền, lộ dữ liệu, secret và cấu hình triển khai Java backend khi có task bảo mật.
---

# Rà soát bảo mật

Lần theo từng route được bảo vệ từ xác thực đến truy vấn dữ liệu có owner scope. Kiểm tra cờ session cookie, CSRF, CORS allowlist, hash/bootstrap mật khẩu, đoán ID tài nguyên, log redaction, lộ Actuator và secret theo `docs/BE_JAVA_MASTER_PLAN.md`. Xác thực phát hiện quan trọng bằng test hoặc request tái hiện khi khả thi. Báo mức độ, đường dẫn, điều kiện khai thác và cách sửa; ghi vào file review task. Không mở rộng một task thường thành audit toàn diện khi không cần; không tuyên bố bảo mật đạt khi chưa chạy kiểm tra liên quan.
