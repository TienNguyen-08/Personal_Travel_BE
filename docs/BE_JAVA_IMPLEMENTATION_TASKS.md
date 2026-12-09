# Java backend — thứ tự triển khai

Nguồn chính: [kế hoạch tổng thể](BE_JAVA_MASTER_PLAN.md). Trạng thái task được theo dõi bằng `python3 scripts/task_state.py list`; đừng suy ra từ thứ tự trong bảng. MVP gồm 33 BE task, phần mở rộng gồm 6 task. Theo yêu cầu CRUD user local, BE-105 được thêm sau BE-102 và trước BE-103.

## Nguyên tắc

- Làm từng task theo phụ thuộc. Mỗi task cần mã hoặc tài liệu, test phù hợp, kết quả thực tế, commit và [file review](../backend-java/docs/reviews/TEMPLATE.md) trước khi hoàn tất.
- Mỗi phase kết thúc bằng gate có thể kiểm chứng trên checkout sạch. Không đưa Google Places, expense hoặc Python/AI vào runtime Java MVP.
- ADR đã chốt phiên bản Spring Boot/Gradle, session auth, trạng thái trip/quyền sửa terminal và giao thức revision; xem [thư mục ADR](../backend-java/docs/adr/).

## Thứ tự MVP

| Đợt | Task theo thứ tự | Đầu ra và kiểm chứng | Phụ thuộc |
| --- | --- | --- | --- |
| 0A — Khởi tạo | BE-001 → BE-002 → BE-004 | Gradle/Spring Boot/Java 21; Compose PostGIS/Flyway; `clean check`, context test, migration DB mới, Testcontainers | Không |
| 0B — Quy ước | BE-005 → BE-030 → BE-003 | ADR/ERD/ranh giới module, architecture test; Problem Details, validation, request ID, OpenAPI | 0A |
| 1 — Auth | BE-101 → BE-102 → BE-105 → BE-103 → BE-104 | Bootstrap user an toàn, session cookie/CSRF/CORS, CRUD user local có admin, owner scope, test 401/khác owner | 0B |
| 2A — Place cơ bản | BE-201 → BE-031 → BE-202 → BE-205 | Schema, hợp đồng đọc/ghi, CRUD/archive, xử lý trùng và cách ly owner | 1 |
| 2B — Tìm place | BE-032 → BE-033 → BE-203 → BE-204 | Sort whitelist + ID tie-breaker, Specification có owner, pagination/filter, `ST_DWithin`/GiST trên PostGIS | 2A |
| 3A — Trip cơ bản | BE-301 → BE-035 → BE-302 → BE-303 | Schema/constraint, transition table, CRUD/sinh day, ghi item theo revision | 2 |
| 3B — Nhất quán | BE-304 → BE-305 → BE-306 | Reorder/move nguyên tử, revision cũ trả 409, rollback, đổi ngày/xóa và DTO tránh N+1 | 3A |
| 3C — Java SE | BE-036 → BE-037 | Thống kê và cảnh báo trùng lịch; test rỗng/nhiều ngày, overlap, tiếp giáp, timezone | 3B |
| 4 — Phát hành | BE-401 → BE-402 → BE-403 → BE-404 → BE-405 | Log có redaction, test/coverage, đo hiệu năng, bảo mật/backup/image, API smoke test/OJT/release | 3 |

Gate phase 0: checkout sạch build được, DB mới migrate/Hibernate validate, lỗi API nhất quán. Phase 1: user chưa đăng nhập hoặc khác owner không đọc được dữ liệu bảo vệ. Phase 2: tạo/tìm/sửa/archive place thủ công. Phase 3: mọi ghi itinerary dùng revision chung, không ghi đè âm thầm và thao tác sai rollback. Phase 4: triển khai mới, test quan trọng và restore đều qua.

## Phần mở rộng sau MVP

| Nhánh | Thứ tự | Điều kiện |
| --- | --- | --- |
| Map provider | BE-501 → BE-034 → BE-502 → BE-504 nếu dùng WebClient reactive | Xác nhận billing/quota/field mask/retention/API key; place thủ công vẫn độc lập |
| Expense | BE-503 → BE-038 | Chốt currency/làm tròn; tổng riêng theo currency, không tự quy đổi |

## Lịch sử khởi tạo và bằng chứng

BE-001 đã chọn Java 21, Spring Boot 3.5.16 và Gradle 8.14.6, tạo skeleton/context test. BE-002 đã thêm Compose PostGIS/Flyway và test DB mới. BE-004 đã thêm Testcontainers/JaCoCo; BE-005 đã chốt ADR/ERD/runbook. BE-030 thêm architecture test; BE-003 thêm hợp đồng lỗi HTTP, validation, request ID và OpenAPI. BE-101 thêm Flyway V2 `users`, hash bcrypt và bootstrap từ file secret; quality gate local qua với Testcontainers PostGIS, còn script Compose DB riêng chưa qua do Docker Desktop lỗi. BE-102 thêm API auth/session/CSRF/CORS và test HTTP trên PostGIS; quality gate local qua. Bằng chứng thực tế và luồng kiến trúc của từng task nằm tại `backend-java/docs/ojt/` và `backend-java/docs/reviews/`. Mentor xác nhận OJT là bước riêng; không tự đánh dấu.

Ước lượng ban đầu: MVP 17–25 ngày công, phần mở rộng 4–7 ngày; chưa tính frontend và mentor review.
