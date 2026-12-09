# CRUD user local — BE-105

Các route dưới đây chỉ tồn tại khi chạy profile `local`, trên HTTP loopback `127.0.0.1`. Tài khoản bootstrap là admin duy nhất. Client phải đăng nhập theo [luồng session/CSRF](auth-api.md); mọi thao tác ghi cần cookie session và `X-CSRF-TOKEN` hiện tại. User thường đăng nhập được nhưng không có quyền quản lý user. Không có đăng ký công khai.

| Method | Route | Kết quả |
| --- | --- | --- |
| `POST` | `/api/v1/users` | Tạo user thường từ `{"login":"...","password":"..."}`, trả 201 và user DTO |
| `GET` | `/api/v1/users?page=0&size=20` | Danh sách sắp theo login rồi ID; `size` từ 1 đến 100; trả `items`, `page`, `size`, `total` |
| `GET` | `/api/v1/users/{id}` | Đọc user theo UUID |
| `PATCH` | `/api/v1/users/{id}` | Đổi `login` và/hoặc `password`; ít nhất một trường |
| `DELETE` | `/api/v1/users/{id}` | Xóa user thường, trả 204; nếu đang có dữ liệu phụ thuộc trả 409 |

User DTO chỉ gồm `id`, `login`, `admin`, `createdAt`, `updatedAt`; không có hash hay mật khẩu. Login được chuẩn hóa lowercase, phải đúng định dạng 3–120 ký tự ASCII cho phép; mật khẩu dài ít nhất 12 ký tự và tối đa 72 byte UTF-8, không có control character. Login trùng trả 409 `LOGIN_CONFLICT`, ID không tồn tại trả 404 `NOT_FOUND`, không có session trả 401, user thường trả 403, CSRF sai trả 403. Admin bootstrap không được đổi login hoặc bị xóa (`409 ADMIN_IMMUTABLE`). Thay đổi login/mật khẩu và xóa user làm session cũ của user đó không còn hợp lệ ở request kế tiếp.

Flyway V3 thêm `users.is_admin`; migration nâng cấp đánh dấu user cũ đầu tiên là admin. Bootstrap trên DB trống tạo admin. DB local dùng named volume của Compose và giữ dữ liệu giữa các lần khởi động. Test tự động dùng PostGIS Testcontainers tạm; [bằng chứng BE-105](ojt/BE-105.md) ghi riêng kết quả smoke test trên volume local.
