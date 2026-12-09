# ADR 0006: Quản lý user trên DB local qua REST API

Trạng thái: Đã chấp nhận cho BE-105 (2026-12-09)

## Bối cảnh

ADR 0003 dùng bootstrap một user và không có đăng ký công khai. Người dùng yêu cầu CRUD user qua REST API có xác thực trên DB local lưu bền để quan sát dữ liệu thật; test Testcontainers trước đây chỉ dùng DB tạm. Place/trip chưa có bảng, nhưng owner scope sắp triển khai cần nhiều danh tính để kiểm tra.

## Quyết định

- Thêm BE-105 sau BE-102. `POST/GET /api/v1/users`, `GET/PATCH/DELETE /api/v1/users/{id}` chỉ có trong profile `local`, và chỉ tài khoản bootstrap có cờ `is_admin=true` được quản lý user. Không mở đăng ký công khai hoặc route này ở profile triển khai khác.
- Flyway V3 thêm `users.is_admin BOOLEAN NOT NULL DEFAULT false`; nếu DB đã có user từ BE-101 thì user đầu tiên trở thành admin. Bootstrap trên DB trống tạo admin. API chỉ tạo user thường, không có cách gán/quảng bá admin qua client. Không cho đổi login hoặc xóa admin bootstrap, tránh mất quyền quản trị và xung đột cấu hình bootstrap khi khởi động lại.
- CRUD dùng DTO; response không chứa hash. Tạo/đổi mật khẩu dùng cùng quy tắc BE-101 và bcrypt. Login unique, cập nhật trùng trả 409; ID khác hoặc không có trả 404. Xóa user đang có dữ liệu phụ thuộc trả 409; DB FK vẫn là chốt chặn cuối. User bị xóa không được tiếp tục dùng session đã phát.
- `local` bind HTTP loopback. DB Compose local giữ named volume; kiểm chứng trên DB đó phải báo rõ DB/name, schema, số bản ghi trước/sau và response HTTP, không in mật khẩu hoặc hash. Test tự động vẫn dùng Testcontainers DB tạm riêng để lặp lại được.

## Phương án đã cân nhắc

- CRUD không xác thực hoặc đăng ký công khai gây lộ user và ghi DB ngoài ý muốn.
- Chỉ thêm CLI không đáp ứng yêu cầu REST API đã xác nhận.
- Dùng Testcontainers làm bằng chứng duy nhất không chứng minh dữ liệu tồn tại trong DB local sau khi test.

## Hệ quả và kiểm chứng

BE-105 thêm migration, auth service/repository, route local, test HTTP/DB cho create/read/list/update/delete, 401/403, duplicate, validation, CSRF và session sau delete. Cần chạy smoke test bằng server thật với volume local và truy vấn DB sau thao tác. BE-103 tiếp tục owner scope; BE-104 kiểm tra khác owner trên tài nguyên nghiệp vụ khi có schema hoặc fixture phù hợp.
