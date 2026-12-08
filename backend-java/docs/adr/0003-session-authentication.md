# ADR 0003: Xác thực bằng session và danh tính owner

Trạng thái: Đã chấp nhận cho BE-005 (2026-12-08)

## Bối cảnh

MVP là Spring MVC độc lập, ban đầu có một user nhưng vẫn phải cách ly dữ liệu theo owner. BE-101/102 sẽ triển khai xác thực; hiện chưa có bảng user hoặc security filter.

## Quyết định

- Dùng HTTP session phía server. Principal đã xác thực cung cấp UUID của user; client không được tự chọn owner ID trong body/query.
- Khởi tạo tài khoản đầu từ cấu hình local/deployment được cung cấp rõ, hash mật khẩu, không có mật khẩu mặc định hoặc endpoint đăng ký công khai. BE-101 chọn cơ chế bootstrap cụ thể.
- Session cookie có HttpOnly. Bật Secure khi dùng TLS; local HTTP loopback là ngoại lệ được ghi rõ. Chốt SameSite tường minh, bảo vệ request thay đổi trạng thái bằng CSRF token của Spring Security; SameSite không thay thế CSRF. Credentialed CORS chỉ cho phép origin cấu hình, không dùng wildcard.
- Route `/api/v1` được bảo vệ cần xác thực. Không có session trả 401. Truy vấn tài nguyên của owner khác trả 404 không tiết lộ, giống tài nguyên không tồn tại. 403 dành cho thao tác bị quy tắc toàn cục từ chối dù đã xác thực. BE-003/102 triển khai hợp đồng response.
- Lấy owner ID tại ranh giới API/security rồi truyền vào application service. Mọi đọc, tìm kiếm, cập nhật và xóa tài nguyên đều lọc owner. FK không tự tạo ra phân quyền.

## Phương án đã cân nhắc

- Bearer token cần phát hành, lưu, hết hạn và thu hồi token trước khi có mobile client.
- Đăng ký công khai tạo đường lập tài khoản chưa được kiểm soát trong MVP một user.

## Hệ quả và kiểm chứng

BE-102 phải định nghĩa thời hạn session và cách giao CSRF token trong API. BE-104 phải kiểm tra qua HTTP: thiếu session, owner hợp lệ, owner khác, CSRF bị từ chối và CORS. Cờ cookie deployment cần được review khi cấu hình TLS. ADR này chưa khẳng định các control đã triển khai.
