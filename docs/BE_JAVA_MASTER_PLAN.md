# Kế hoạch tổng thể Java backend — Personal Travel Planner

Phiên bản: 1.1 | Trạng thái: Đang triển khai | Xem task: `python3 scripts/task_state.py list`

## 1. Mục tiêu và phạm vi

Xây dựng Java backend độc lập cho ứng dụng lập kế hoạch du lịch cá nhân và tạo bằng chứng OJT Giai đoạn 2 có thể kiểm chứng. Python Travel Intelligence Engine được hoãn; Java MVP không cần Python service, tải video, embedding hoặc credential AI. Người dùng tạo place thủ công là luồng nhập liệu chính. Ban đầu workspace có một user, nhưng bản ghi vẫn phải giới hạn theo owner để sau này mở rộng.

MVP gồm xác thực, kho place, tìm kiếm không gian, trip/day/item itinerary có thứ tự, bảo vệ ghi đồng thời, test tự động, thiết kế module SOLID, design pattern có lý do, validation/thống kê bằng Java SE và chạy local. Google Places và expense chỉ là phần mở rộng tùy chọn. Tối ưu tuyến đường, đồng bộ offline, AI ingestion và mobile client được hoãn.

## 2. Baseline công nghệ

Java 21 LTS, Spring Boot 3.5.16, Gradle Wrapper 8.14.6, Spring MVC, Spring Data JPA/Hibernate, PostgreSQL 16 + PostGIS, Flyway, Spring Security, Bean Validation, OpenAPI, Actuator, SLF4J/Logback, JUnit 5, Mockito, Testcontainers, JaCoCo, Docker Compose và GitHub Actions. WebClient chỉ tùy chọn cho tích hợp ngoài; không chạy JPA đồng bộ trên reactive event loop. SonarQube tùy chọn nếu có hạ tầng. Java MVP không dùng Redis, Kafka hay vector database.

## 3. Kiến trúc

```mermaid
flowchart LR
  Client[Client] --> REST[Spring MVC REST API]
  REST --> Security[Spring Security]
  Security --> Auth[Auth]
  Security --> Place[Place]
  Security --> Trip[Trip]
  Trip --> Place
  Security --> Expense[Expense - tùy chọn]
  Expense --> Trip
  Auth --> DB[(PostgreSQL + PostGIS)]
  Place --> DB
  Trip --> DB
  Expense --> DB
  Place --> Maps[Map provider - tùy chọn]
  Place -. tương lai .-> AI[Python AI service]
```

Dùng modular monolith chia package theo tính năng. Mỗi module sở hữu entity/repository. Liên module gọi qua application interface, không dùng repository của module khác. Application service giữ transaction. Controller dùng DTO request/response, không trả JPA entity. Ưu tiên composition đơn giản, không tạo abstraction suy đoán. [Kiến trúc và ERD dự kiến](../backend-java/docs/architecture.md) mô tả cụ thể.

```text
backend-java/
  src/main/java/com/travelplanner/
    auth/{api,application,domain,infrastructure}/
    place/{api,application,domain,infrastructure}/
    trip/{api,application,domain,infrastructure}/
    expense/                         # tùy chọn
    shared/{config,error,security,observability}/
  src/main/resources/db/migration/
  src/test/java/com/travelplanner/
  docs/{adr,ojt,reviews}/
  build.gradle
  settings.gradle
  compose.yaml
  Dockerfile
  .env.example
```

### 3.1. SOLID, design pattern và Java SE bắt buộc

| Nguyên tắc | Quy tắc triển khai | Kiểm chứng |
| --- | --- | --- |
| SRP | Tách place command, search, mapping và validation khi trách nhiệm khác nhau | Unit test tập trung và review |
| OCP | Mở rộng search/sort được hỗ trợ mà không sửa nghiệp vụ không liên quan | Thêm strategy, test hành vi cũ |
| LSP | Implementation tuân thủ hợp đồng kết quả, lỗi và thứ tự | Contract test dùng chung |
| ISP | Chỉ lộ interface đọc/ghi/tìm cần thiết cho consumer | Review phụ thuộc |
| DIP | Application service phụ thuộc domain/application port; infrastructure triển khai | Constructor injection và architecture test |

| Pattern | Phạm vi | Task |
| --- | --- | --- |
| Repository | Ranh giới persistence JPA | BE-201, BE-301 |
| Strategy | Chuyển chính sách sort place thành sort criteria ở DB | BE-032 |
| Specification | Filter động kết hợp được với owner scope bắt buộc | BE-033 |
| Adapter | Chuyển đổi map provider bên ngoài | BE-501, BE-034 tùy chọn |
| Builder | Chỉ dùng cho search criteria bất biến phức tạp khi có lý do | BE-033 |
| State | Ban đầu dùng enum transition; chỉ dùng polymorphic State nếu độ phức tạp tăng | BE-035 |
| Factory / Observer | Hoãn đến khi provider hoặc domain event cần | Tương lai |

Yêu cầu Java SE: dùng collection/stream cho tổng hợp itinerary có giới hạn; record cho DTO/value object bất biến; generic cho pagination; enum cho category/status; Optional cho lookup phù hợp; domain exception cho thao tác sai; Comparator cho sắp xếp in-memory có giới hạn; `java.time` cho lịch. Expense tùy chọn dùng BigDecimal và tổng theo currency. CompletableFuture/virtual thread chỉ là thử nghiệm khi đo đạc I/O chứng minh cần; không trộn mô hình đồng thời vô cớ.

Hợp đồng API cần thêm `GET /trips/{id}/statistics`, `GET /trips/{id}/itinerary/conflicts` và `PATCH /trips/{id}/status`. Đổi status phải kiểm tra owner và revision. [ADR 0005](../backend-java/docs/adr/0005-trip-lifecycle-and-revision.md) chốt transition và quyền sửa terminal. Thống kê/conflict chỉ đọc, có owner scope. Test chồng lịch theo nửa khoảng `[start,end)`, duration dương và timezone của trip.

## 4. Domain và dữ liệu

```mermaid
erDiagram
  USERS ||--o{ PLACES : "sở hữu"
  USERS ||--o{ TRIPS : "sở hữu"
  PLACES ||--o{ PLACE_SOURCES : "có nguồn"
  TRIPS ||--o{ TRIP_DAYS : "gồm"
  TRIP_DAYS ||--o{ TRIP_ITEMS : "xếp lịch"
  PLACES ||--o{ TRIP_ITEMS : "được tham chiếu"
  TRIPS ||--o{ EXPENSES : "ghi chi phí"
```

| Entity | Trường/constraint thiết yếu |
| --- | --- |
| `users` | UUID, login unique, password hash, timestamp |
| `places` | UUID, owner_id, name, category, address, geography(Point,4326) có thể rỗng, notes, version, archived_at |
| `place_sources` | UUID, place_id, source_type, original_url tùy chọn; nguồn do user cung cấp |
| `trips` | UUID, owner_id, title, start_date, end_date, timezone, status, revision |
| `trip_days` | UUID, trip_id, local_date; unique(trip_id,local_date) |
| `trip_items` | UUID, trip_day_id, place_id, position, planned_start/duration_minutes có thể rỗng, notes; unique(day,position) |
| `expenses` tùy chọn | UUID, trip_id, amount numeric, currency, category, incurred_at, note |

Quy tắc: `start_date <= end_date`; day nằm trong khoảng ngày trip; từ chối đổi ngày nếu làm mất item đã xếp; place của item và trip cùng owner; archive place được tham chiếu thay vì xóa lịch sử. Lưu instant UTC, hiểu ngày/giờ itinerary theo timezone trip. Tiền dùng BigDecimal, không dùng float. Index FK/owner filter và GiST cho geography. Tìm bán kính dùng `ST_DWithin` theo mét, kiểm tra biên tọa độ. Flyway sở hữu schema; Hibernate `ddl-auto=validate`. DB constraint và application validation phải được định nghĩa cùng nhau.

## 5. Baseline API

Mọi route dưới `/api/v1`. Dùng JSON DTO, pagination, validation và RFC 9457 Problem Details. Thiếu credential trả 401; truy cập không có quyền trả 403 hoặc 404 không tiết lộ một cách nhất quán; revision conflict trả 409. Ghi hợp đồng trong OpenAPI.

| Method | Route | Mục đích |
| --- | --- | --- |
| POST | /auth/login | Xác thực |
| POST | /auth/logout | Kết thúc session |
| GET | /auth/me | User hiện tại |
| POST/GET | /places | Tạo/liệt kê place |
| GET/PATCH/DELETE | /places/{id} | Đọc/sửa/archive |
| GET | /places/nearby | Tìm theo bán kính |
| POST/GET | /trips | Tạo/liệt kê trip |
| GET/PATCH/DELETE | /trips/{id} | Đọc/sửa/xóa trip |
| GET | /trips/{id}/itinerary | Đọc itinerary với revision |
| POST | /trips/{id}/days/{dayId}/items | Thêm item |
| PATCH/DELETE | /trips/{id}/items/{itemId} | Sửa/xóa item |
| PUT | /trips/{id}/itinerary/order | Sắp/chuyển item nguyên tử với expectedRevision |
| GET/POST | /trips/{id}/expenses | Expense tùy chọn |
| GET | /places/provider-search | Map search tùy chọn |

[ADR 0003](../backend-java/docs/adr/0003-session-authentication.md) chốt session phía server, cookie HttpOnly/Secure, CSRF, CORS giới hạn và bootstrap user từ cấu hình an toàn. Không có mật khẩu mặc định hoặc đăng ký công khai. Mọi resource query có owner scope. Token mobile là quyết định sau.

## 6. Lộ trình triển khai

Tổng 39 task: 33 MVP và 6 tùy chọn. ID BE-030 đến BE-038 đến từ phần mở rộng kỹ năng; BE-105 là CRUD user local theo [ADR 0006](../backend-java/docs/adr/0006-local-user-management.md). Chạy theo phase/phụ thuộc, không theo số. Trạng thái checkbox được `task_state.py` cập nhật. Mỗi task cần mã hoặc tài liệu, test phù hợp, commit, bằng chứng và [file review](../backend-java/docs/reviews/TEMPLATE.md) nêu luồng kiến trúc/kết quả test; chỉ đánh dấu hoàn tất khi gate đạt.

### Phase 0 — Nền tảng (6 task)

- [x] BE-001 Khởi tạo Gradle/Spring Boot, Java toolchain và package module. Gate: build sạch, context test qua.
- [x] BE-002 Docker Compose PostgreSQL/PostGIS, profile, secret và Flyway. Gate: DB mới migrate, Hibernate validate.
- [x] BE-003 Lỗi API chuẩn, validation, request ID và OpenAPI. Gate: request sai có hợp đồng lỗi nhất quán.
- [x] BE-004 CI build/test, báo cáo JaCoCo và Testcontainers. Gate: CI tái lập được từ checkout sạch.
- [x] BE-005 ADR, ERD, quy tắc ranh giới module và runbook local. Gate: review kiến trúc và ownership.
- [x] BE-030 Áp dụng SOLID cho kiến trúc module. Gate: quy tắc phụ thuộc, service tập trung, constructor injection, architecture test; ghi lý do abstraction.

### Phase 1 — Xác thực (5 task)

- [x] BE-101 Schema/repository user, bootstrap an toàn và hash mật khẩu.
- [x] BE-102 Login/logout/me, bảo mật session, cấu hình CSRF/CORS.
- [ ] BE-105 CRUD user qua REST API có xác thực trong profile local; admin bootstrap quản lý user thường, kiểm chứng trên DB local lưu bền và test case HTTP/DB.
- [ ] BE-103 Quy ước phân quyền theo owner và kiểm tra ở service.
- [ ] BE-104 Integration test bảo mật: chưa đăng nhập, đúng owner và khác owner.

Gate: không đọc được dữ liệu bảo vệ khi thiếu credential hoặc khác owner; không có secret trong repository.

### Phase 2 — Kho place (8 task)

- [ ] BE-201 Migration place/source, JPA mapping và repository.
- [ ] BE-202 CRUD thủ công, category, notes, source URL và archive.
- [ ] BE-203 Pagination, filter, sort ổn định; tiện ích mapping/validation Java SE.
- [ ] BE-204 Tìm bán kính PostGIS và index GiST; integration test trên PostGIS thật.
- [ ] BE-205 Xử lý trùng và cách ly owner; ghi chính sách merge thủ công.
- [ ] BE-031 Hợp đồng đọc/tìm/ghi place riêng khi consumer cần; test khả năng thay thế và đảo ngược phụ thuộc.
- [ ] BE-032 Strategy sort place cho các chế độ hỗ trợ; sort pagination ở SQL, whitelist field và ID tie-breaker. Gate: test sort/pagination.
- [ ] BE-033 JPA Specification kết hợp filter category, city/address và field lưu khác. Gate: test kết hợp/rỗng/owner. Rating filter tùy chọn đến khi có provider data hợp lệ.

Gate: user tạo/tìm/sửa/archive place thủ công, không cần API ngoài.

### Phase 3 — Trip và itinerary (9 task)

- [ ] BE-301 Migration trip/day/item, Hibernate mapping và constraint.
- [ ] BE-302 CRUD trip và sinh day trong một transaction.
- [ ] BE-303 Thêm/sửa/xóa itinerary item với kiểm tra owner và ngày.
- [ ] BE-304 Reorder/chuyển day nguyên tử bằng expectedRevision và khóa hàng trip hoặc optimistic concurrency tương đương.
- [ ] BE-305 Quy tắc đổi ngày/xóa trip; test rollback và FK integrity.
- [ ] BE-306 DTO đọc itinerary và tối ưu query tránh N+1.
- [ ] BE-035 Enum lifecycle và transition tường minh (`DRAFT`, `PLANNED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`). Gate: test transition được phép/bị cấm; chỉ dùng full State Pattern khi cần.
- [ ] BE-036 Thống kê trip bằng collection, stream, record và nhóm theo day/category. Gate: test trip rỗng/nhiều ngày.
- [ ] BE-037 Phát hiện trùng lịch bằng `java.time`, duration và nửa khoảng; bỏ item chưa xếp. Gate: test overlap, tiếp giáp, duration sai, timezone/ranh giới ngày; trả cảnh báo, không tự sửa itinerary.

Gate: ghi đồng thời không ghi đè âm thầm; move sai giữ nguyên dữ liệu.

### Phase 4 — Chất lượng và phát hành MVP (5 task)

- [ ] BE-401 Annotation AOP timing/logging; che secret và payload.
- [ ] BE-402 Unit/integration test cho use case cốt lõi; coverage có assertion có ý nghĩa.
- [ ] BE-403 Đo hiệu năng bằng EXPLAIN ANALYZE, query count và seed tái lập; báo trước/sau.
- [ ] BE-404 Review bảo mật, hạn chế Actuator, smoke test backup/restore và Docker image.
- [ ] BE-405 API smoke test đầu-cuối, README, review bằng chứng OJT và release tag MVP.

Gate: triển khai từ đầu, test quan trọng và restore đều thành công; không phụ thuộc AI.

### Phase 5 — Phần mở rộng tùy chọn (6 task)

- [ ] BE-501 Map Provider interface/Google Places adapter; field mask, timeout, quota và policy.
- [ ] BE-502 Xác nhận ứng viên provider và khử trùng Place ID; không bịa rating.
- [ ] BE-503 CRUD expense và tổng theo currency; test transaction/precision.
- [ ] BE-504 WebClient reactive tùy chọn với StepVerifier; không chạy JPA đồng bộ trên event loop.
- [ ] BE-034 Contract test Map Provider Adapter và dịch DTO; phụ thuộc BE-501. Gate: mock HTTP thành công, rỗng, timeout, provider error.
- [ ] BE-038 Tính expense/budget bằng BigDecimal với currency và quy tắc làm tròn rõ; phụ thuộc BE-503. Gate: precision, tổng rỗng, nhiều currency; không tự quy đổi.

Gate: phần mở rộng không phá luồng thủ công độc lập.

## 7. Giao dịch và đồng thời

Để reorder, khóa hàng trip trong transaction, so sánh expectedRevision, kiểm tra ID/owner mọi item ảnh hưởng, cập nhật position không va unique tạm (position hai bước hoặc unique deferred), tăng revision rồi commit. Mọi ghi itinerary dùng cùng giao thức revision/khóa. Revision cũ trả 409. Không giữ transaction DB khi gọi API ngoài. Test request đồng thời bằng transaction độc lập và xác nhận rollback với input sai.

## 8. Kế hoạch bằng chứng OJT Giai đoạn 2

Tối thiểu năm task đã triển khai thể hiện năm kỹ năng Giai đoạn 1 khác nhau, cộng xác nhận mentor. Mục tiêu là 11 kỹ năng chính trong MVP. Chỉ ghi kỹ năng khi có bằng chứng thực tế.

| OJT ID | Kỹ năng chính | Triển khai | Bằng chứng/kết quả mong đợi |
| --- | --- | --- | --- |
| OJT-01 | Thiết kế phần mềm | BE-005 kiến trúc module | ADR, sơ đồ, ranh giới package |
| OJT-02 | Thiết kế DB | BE-201 / BE-301 | ERD, migration, constraint, schema test |
| OJT-03 | Spring Security | BE-102 / BE-104 | Cấu hình và test 401/403/owner |
| OJT-04 | Java Hibernate | BE-301 / BE-306 | Entity mapping, query count, integration test |
| OJT-05 | Nhất quán DB | BE-304 / BE-305 | Transaction, revision cũ, rollback |
| OJT-06 | Spring AOP | BE-401 | Aspect, annotation, log timing đã che dữ liệu |
| OJT-07 | Kiểm thử Java | BE-402 | Báo cáo JUnit/Mockito/Testcontainers |
| OJT-08 | Đo hiệu năng | BE-403 | Dataset, EXPLAIN, số đo trước/sau |
| OJT-09 | SOLID | BE-030 / BE-031 | Sơ đồ phụ thuộc, interface tập trung, architecture/contract test |
| OJT-10 | Design Pattern | BE-032 / BE-033 | Sơ đồ Strategy/Specification, source và test |
| OJT-11 | Java SE | BE-035 / BE-036 / BE-037 | Enum, record, collection, stream, java.time và boundary test |

Kế hoạch bao phủ 11/13 kỹ năng trong MVP; Spring WebFlux chỉ tùy chọn qua BE-504 nếu triển khai/test reactive. Spring Batch được hoãn. Adapter và tính tiền tùy chọn củng cố kỹ năng đã có. Không ghi kỹ năng chỉ vì thêm dependency.

Mẫu bằng chứng: task ID, kỹ năng, vấn đề, mô tả triển khai, đường dẫn source, commit, lệnh/kết quả test, ảnh/log đã che dữ liệu, kết quả thực, tên/ngày/trạng thái mentor. Dự án tự làm phải nộp source theo yêu cầu OJT. File review BE task theo [mẫu riêng](../backend-java/docs/reviews/TEMPLATE.md).

## 9. Test và release gate

Unit test cho validation/domain; MVC/security test; Testcontainers PostgreSQL/PostGIS integration test; test đồng thời với transaction riêng; provider mock HTTP test tùy chọn. Bao phủ đường thành công, lỗi, cách ly owner, input trùng, biên ngày, rollback và revision cũ. CI chạy `./gradlew clean check`. Báo coverage và tìm lỗ hổng logic quan trọng, không coi chỉ số coverage là chứng cứ duy nhất. Fixture không chứa dữ liệu production/API key.

## 10. Mốc và ước lượng

Nền tảng 2–4 ngày; auth 2–3; place 4–5; trip 6–9; quality/release 3–4. MVP ước 17–25 ngày công lập trình (gồm task kỹ năng bổ sung), chưa tính mentor review/frontend. Phần mở rộng 4–7 ngày. Đây là ước lượng, không phải cam kết.

## 11. Rủi ro và quyết định

- Phình phạm vi: khóa MVP; expense/maps/AI để tùy chọn hoặc hoãn.
- Thứ tự đồng thời: một giao thức revision và integration test.
- Bảo mật: session/CSRF, owner check, CORS giới hạn, secret ngoài Git.
- Giá/điều khoản provider: kiểm tra billing/retention Google Places trước tích hợp; chỉ lưu provider ID khi được phép, lấy dữ liệu động phù hợp.
- Tương thích Java/Spring: BE-001 đã cố định phiên bản và kiểm tra Gradle/JDK.
- Nghiệm thu OJT: mentor phải xác nhận bằng chứng; kế hoạch không đủ.

Baseline đã chấp nhận: [Java/Gradle](../backend-java/docs/adr/0001-foundation-baseline.md), [PostGIS local](../backend-java/docs/adr/0002-postgis-and-migrations.md), [session](../backend-java/docs/adr/0003-session-authentication.md), [quyền sở hữu module](../backend-java/docs/adr/0004-module-ownership.md), [trip lifecycle/revision](../backend-java/docs/adr/0005-trip-lifecycle-and-revision.md), [CRUD user local](../backend-java/docs/adr/0006-local-user-management.md). Đích triển khai, map provider, expense và xác thực mobile tương lai còn mở. Hợp đồng Python API được hoãn; không thêm endpoint AI hoặc pgvector placeholder.

## 12. Quy tắc thực hiện của coding agent

Đọc kế hoạch và ADR liên quan. Làm một task mỗi lần. Trước khi sửa, xác định file, ràng buộc và test nghiệm thu. Giữ phạm vi; không âm thầm đổi kiến trúc/dependency. Chạy test và báo kết quả/lỗi/vấn đề mở thực tế. Review diff và ghi [file review theo task](../backend-java/docs/reviews/TEMPLATE.md) với luồng kiến trúc sau task. Chỉ cập nhật checklist sau khi kiểm chứng và có commit/bằng chứng. Không bịa log, benchmark hay phê duyệt mentor.

## 13. Bước tiếp theo

1. Thực hiện BE-105 để quản lý user trong DB local qua REST API có xác thực; sau đó BE-103 về owner scope.
2. Gate Phase 0 đã qua trong worktree sạch; tiếp tục Phase 1 trước place/trip.
3. Gửi mapping OJT cho mentor xem; không tự ghi xác nhận.
