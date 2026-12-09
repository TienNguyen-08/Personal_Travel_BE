# Hợp đồng xác thực session — BE-102

Mọi route dưới `/api/v1` cần session đã đăng nhập, trừ `GET /api/v1/auth/csrf` và `POST /api/v1/auth/login`. `GET /actuator/health` và `/v3/api-docs` được đọc công khai. Không có endpoint đăng ký. Danh tính trả về gồm UUID `id`, `login` và cờ `admin`; client không được gửi owner ID để chọn dữ liệu. [CRUD user local](user-management-api.md) chỉ dành cho admin bootstrap.

## Luồng client

1. Gọi `GET /api/v1/auth/csrf` và giữ cookie session. Response có `headerName: "X-CSRF-TOKEN"` và `token`.
2. Gọi `POST /api/v1/auth/login` với cùng cookie, header CSRF vừa nhận và JSON `{"login":"...","password":"..."}`. Thành công trả 200 với `id`/`login`; session ID được đổi và CSRF token cũ bị hủy.
3. Gọi lại `GET /api/v1/auth/csrf` bằng cookie sau login. Gửi token mới ở mọi `POST`, `PATCH`, `PUT`, `DELETE` tiếp theo.
4. `GET /api/v1/auth/me` trả user hiện tại. `POST /api/v1/auth/logout` cần cookie và token CSRF hiện tại; thành công trả 204 và hủy session.

Session hết hạn sau 30 phút không hoạt động. Cookie `HttpOnly`, `SameSite=Lax`; `Secure=true` mặc định. Profile `local` trên HTTP loopback đặt `Secure=false`; đặt `APP_SESSION_COOKIE_SECURE=true` nếu local chạy qua TLS. Trình duyệt dùng `credentials: "include"` cho các request; API không trả token đăng nhập trong JSON.

`APP_ALLOWED_ORIGINS` là danh sách origin tường minh, phân tách bằng dấu phẩy; mặc định rỗng nên không có truy cập CORS. Wildcard bị từ chối khi khởi động. Chỉ các origin được cấu hình được nhận credentialed CORS; preflight cho phép `Content-Type`, `X-CSRF-TOKEN` và `X-Request-ID`.

Lỗi dùng `application/problem+json` với `code` và `requestId`: thiếu session là 401 `UNAUTHENTICATED`, login sai là 401 `INVALID_CREDENTIALS` với thông báo chung, CSRF hoặc quyền toàn cục bị từ chối là 403 `FORBIDDEN`, JSON sai/thiếu trường là 400 theo [hợp đồng lỗi](api-error-contract.md). Không có hash hoặc password trong response.
