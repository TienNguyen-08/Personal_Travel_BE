# Kiến trúc Java backend và ERD dự kiến

Trạng thái: baseline thiết kế BE-005, có architecture test BE-030. Flyway V1 tạo extension PostGIS, V2 tạo bảng `users`, V3 thêm cờ admin cho CRUD user local theo ADR 0006. Các bảng place và trip bên dưới **mới là kế hoạch**; BE-201 và BE-301 sở hữu migration tương ứng và phải đối chiếu kiểu SQL/constraint thực tế với thiết kế này.

## Ranh giới module

| Module | Dữ liệu/hành vi sở hữu | Hợp đồng liên module được phép |
| --- | --- | --- |
| `auth` | Tài khoản user, hash credential, user ID đã xác thực | Cung cấp UUID principal; không xuất repository/entity |
| `place` | Place, source, archive, tìm kiếm | Application contract đọc/xác nhận place có owner scope cho `trip` |
| `trip` | Trip, day, item, revision, lifecycle, lịch và thống kê | Gọi place application contract với UUID owner đã xác thực |
| `shared` | Lỗi API, request ID, cấu hình, hỗ trợ bảo mật | Không lưu nghiệp vụ hoặc bỏ qua owner |
| `expense` (tùy chọn) | Expense và tổng tiền theo currency | Hoãn; sẽ dùng trip application contract nếu triển khai |

Mã của mỗi feature đặt trong `api`, `application`, `domain`, `infrastructure` khi cần. Controller map DTO rồi ủy quyền; application service giữ transaction và kiểm tra owner; infrastructure sở hữu JPA entity/repository của module. Cấm import `infrastructure`, entity hoặc repository của module khác. Hợp đồng liên module dùng ID và immutable value.

### Quy tắc được kiểm tra từ BE-030

Architecture test tại `src/test/java/com/travelplanner/architecture/` đọc class production đã biên dịch và chạy trong Gradle `check`. `shared` không phụ thuộc feature; `auth` và `place` không phụ thuộc feature khác. `trip` chỉ được dùng interface, record hoặc enum trong `place.application`; `expense` tùy chọn chỉ được dùng hợp đồng tương tự trong `trip.application`. Như vậy consumer không thể lấy repository, entity hoặc concrete service của module khác.

Trong từng feature, `domain` không phụ thuộc `api`, `application` hoặc `infrastructure`; `application` không phụ thuộc `api` hoặc `infrastructure`; `api` không phụ thuộc persistence/JPA/Spring Data; `infrastructure` không phụ thuộc `api`. JPA entity và Spring Data repository phải ở `infrastructure`. Transaction annotation của feature phải ở `application`; field và setter injection bị cấm để dependency hiện rõ qua constructor. Test fixture hợp lệ và cố ý vi phạm chứng minh các rule phát hiện dependency sai.

Với nghiệp vụ tương lai, controller chỉ xử lý HTTP/DTO rồi gọi application service; service tập trung use case, owner check và ranh giới giao dịch. Không thêm interface cho mỗi service: interface chỉ có lý do tại ranh giới module `trip → place`, khi consumer cần hợp đồng hẹp, hoặc khi một adapter cần được thay thế thực sự. `PlaceLookup` trong architecture test chỉ là fixture, chưa phải API production; BE-031 sẽ tạo hợp đồng place thực tế. Không có application service nghiệp vụ ở BE-030, nên các quy tắc hành vi owner/transaction còn cần kiểm thử khi BE-101/202/303 triển khai.

## ERD logic cho MVP

```mermaid
erDiagram
    USERS ||--o{ PLACES : "sở hữu"
    USERS ||--o{ TRIPS : "sở hữu"
    PLACES ||--o{ PLACE_SOURCES : "có nguồn"
    TRIPS ||--o{ TRIP_DAYS : "gồm"
    TRIP_DAYS ||--o{ TRIP_ITEMS : "sắp thứ tự"
    PLACES ||--o{ TRIP_ITEMS : "được tham chiếu"

    USERS {
        uuid id PK
        string login UK
        string password_hash
        boolean is_admin
        timestamptz created_at
        timestamptz updated_at
    }
    PLACES {
        uuid id PK
        uuid owner_id FK
        string name
        string category
        string address
        geography point_4326 "có thể rỗng"
        string notes "có thể rỗng"
        bigint version
        timestamptz archived_at "có thể rỗng"
    }
    PLACE_SOURCES {
        uuid id PK
        uuid place_id FK
        string source_type
        string original_url "có thể rỗng"
    }
    TRIPS {
        uuid id PK
        uuid owner_id FK
        string title
        date start_date
        date end_date
        string timezone
        string status
        bigint revision
    }
    TRIP_DAYS {
        uuid id PK
        uuid trip_id FK
        date local_date
    }
    TRIP_ITEMS {
        uuid id PK
        uuid trip_day_id FK
        uuid place_id FK
        integer position
        time planned_start "có thể rỗng"
        integer duration_minutes "có thể rỗng"
        string notes "có thể rỗng"
    }
```

## Quyền sở hữu và constraint cần triển khai

| Quy tắc | Cách thực thi dự kiến và task sở hữu |
| --- | --- |
| Danh tính tài khoản | Flyway V2 tạo `users.login` unique và check định dạng; BE-101 lưu hash bcrypt, bootstrap từ file secret được chỉ định. Flyway V3 thêm admin duy nhất cho CRUD local có xác thực; không có secret mặc định. |
| Truy cập place | `places.owner_id` tham chiếu `users.id`; mọi place query có user ID đã xác thực. `place_sources` kế thừa owner qua `places`. BE-201/202/205 sở hữu schema/hành vi. |
| Truy cập trip | `trips.owner_id` tham chiếu `users.id`; mọi trip query có user ID đã xác thực. `trip_days` kế thừa owner qua `trips`. BE-301/302 sở hữu schema/hành vi. |
| Cùng owner của item | Item chỉ liên kết place có `owner_id` bằng owner của trip. Trip application service đọc cả hai qua contract có owner scope trong transaction ghi. FK đơn giản không bảo đảm đẳng thức giữa hai bảng; thiết kế đầu dùng application validation, BE-301/303 phải test. Thêm owner column dư và composite FK sau này cần ADR riêng. |
| Ngày và thứ tự | `trips.start_date <= end_date`; `trip_days` unique `(trip_id, local_date)` và nằm trong khoảng trip; `trip_items` unique `(trip_day_id, position)`, position không âm và duration dương nếu có. Application validation xử lý khoảng ngày qua nhiều hàng và timezone. |
| Lịch sử place | Archive place được tham chiếu bằng `archived_at`; không cascade-delete lịch sử trip. Trip read vẫn có thể lấy dữ liệu đã lưu của place archived. |
| Tìm kiếm/quy mô | Index owner FK và list query có owner. Dùng GiST cho geography không rỗng và `ST_DWithin` tính bằng mét. BE-204 kiểm chứng SQL không gian trên PostGIS. |

Đây là yêu cầu thiết kế, không phải khẳng định SQL đã tồn tại. Migration nằm trong Flyway và Hibernate dùng `ddl-auto=validate`. Expense/provider tùy chọn nằm ngoài ERD MVP. [ADR 0003](adr/0003-session-authentication.md) chốt principal; [ADR 0004](adr/0004-module-ownership.md) chốt ranh giới; [ADR 0005](adr/0005-trip-lifecycle-and-revision.md) chốt trạng thái và đồng thời của trip.
