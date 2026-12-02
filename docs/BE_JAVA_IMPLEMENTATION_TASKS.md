# Java Backend — kế hoạch thực hiện

Nguồn: [BE_JAVA_MASTER_PLAN.md](BE_JAVA_MASTER_PLAN.md). Trạng thái task hiện tại được theo dõi bằng `python3 scripts/task_state.py list`; BE-001 tạo skeleton `backend-java/`, BE-002 là task tiếp theo. Phạm vi MVP gồm 32 task BE, phần mở rộng gồm 6 task.

## Nguyên tắc thực hiện

- Làm từng task theo thứ tự phụ thuộc bên dưới. Mỗi task cần mã nguồn hoặc tài liệu, kiểm thử phù hợp, kết quả chạy thực tế và commit tham chiếu trước khi đánh dấu hoàn tất.
- Mỗi phase kết thúc bằng gate có thể kiểm chứng trên checkout sạch. Không đưa Google Places, expense, Python/AI vào đường chạy MVP.
- Chốt trong ADR trước khi triển khai: phiên bản Spring Boot 3.x và Gradle tương thích Java 21; session auth; quy tắc trạng thái trip và quyền sửa terminal state; giao thức revision cho mọi thay đổi itinerary.

## Thứ tự triển khai MVP

| Đợt | Task theo thứ tự | Đầu ra và kiểm chứng chính | Phụ thuộc |
|---|---|---|---|
| 0A — Khởi tạo | BE-001 → BE-002 → BE-004 | Gradle Wrapper, Spring Boot, Java 21; Compose PostGIS và Flyway; CI chạy `./gradlew clean check`, context test và migration trên DB mới | Không |
| 0B — Quy ước | BE-005 → BE-030 → BE-003 | ADR, ERD, ranh giới module và architecture tests; Problem Details, validation, request ID, OpenAPI | 0A |
| 1 — Auth | BE-101 → BE-102 → BE-103 → BE-104 | Bootstrap user an toàn, session cookie/CSRF/CORS; mọi truy vấn owner-scoped; kiểm thử 401 và truy cập chéo owner | 0B |
| 2A — Place core | BE-201 → BE-031 → BE-202 → BE-205 | Schema, port đọc/ghi, CRUD và archive; duplicate policy và owner isolation | 1 |
| 2B — Place search | BE-032 → BE-033 → BE-203 → BE-204 | Sort whitelist với ID tie-breaker; Specification có owner bắt buộc; pagination/filter; `ST_DWithin` và GiST được test trên PostGIS | 2A |
| 3A — Trip core | BE-301 → BE-035 → BE-302 → BE-303 | Schema/ràng buộc; transition table; CRUD/day generation; item mutations theo revision protocol | 2 |
| 3B — Consistency | BE-304 → BE-305 → BE-306 | Reorder/move atomic, stale revision trả 409; rollback, date edit/delete rules; itinerary DTO và kiểm tra N+1 | 3A |
| 3C — Java SE | BE-036 → BE-037 | Thống kê trip và cảnh báo schedule conflict, kiểm thử rỗng/nhiều ngày, overlap, adjacent interval và timezone | 3B |
| 4 — Release | BE-401 → BE-402 → BE-403 → BE-404 → BE-405 | Log timing có redaction; test/coverage; EXPLAIN và query count; security, backup/restore, image; API smoke test, README, OJT evidence, release tag | 3 |

Gate phase 0: checkout sạch build được, DB mới migrate và Hibernate validate; API lỗi nhất quán. Gate phase 1: không đọc được dữ liệu protected khi chưa đăng nhập hoặc khác owner. Gate phase 2: tạo/tìm/sửa/archive place hoàn toàn thủ công. Gate phase 3: mọi mutation itinerary dùng cùng revision protocol, không ghi đè im lặng và thao tác sai rollback toàn bộ. Gate phase 4: triển khai từ đầu, test trọng yếu và restore đều thành công.

## Phần mở rộng sau MVP

| Nhánh | Thứ tự | Điều kiện bắt đầu |
|---|---|---|
| Map provider | BE-501 → BE-034 → BE-502 → BE-504 (nếu dùng WebClient reactive) | Xác nhận billing, quota, field mask, retention và API key; manual place vẫn hoạt động độc lập |
| Expense | BE-503 → BE-038 | Chốt currency/rounding; tổng hợp riêng từng currency, không tự chuyển đổi |

## Việc cần chuẩn bị trước BE-001

1. Ghi ADR chọn phiên bản cụ thể Java 21, Spring Boot 3.x, Gradle và chiến lược session auth theo baseline đã đề xuất.
2. Tạo skeleton `backend-java/`, Gradle Wrapper, package-by-feature, context test; chạy `./gradlew clean check`.
3. Tạo Compose PostgreSQL 16/PostGIS, migration Flyway đầu tiên và test khởi động DB sạch.
4. Mở bảng theo dõi BE/OJT với cột trạng thái, commit, lệnh test, kết quả và bằng chứng; gửi mapping OJT cho mentor xem sớm. Mentor confirmation là bước độc lập, không tự đánh dấu.

Ước lượng từ master plan: 17–25 ngày làm việc cho MVP, 4–7 ngày cho phần mở rộng; chưa gồm frontend và mentor review.
