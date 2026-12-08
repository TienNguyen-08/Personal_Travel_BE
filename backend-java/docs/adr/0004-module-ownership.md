# ADR 0004: Quyền sở hữu module và hợp đồng liên module

Trạng thái: Đã chấp nhận cho BE-005 (2026-12-08)

## Bối cảnh

Kế hoạch chọn modular monolith chia theo tính năng. Trip item tham chiếu place, còn auth sở hữu danh tính. Nếu không quy định ranh giới, module khác có thể truy cập repository/entity và bỏ qua kiểm tra owner.

## Quyết định

- `auth` sở hữu user, hash mật khẩu, bootstrap và danh tính đã xác thực. Module khác chỉ nhận principal/user ID contract, không truy cập user repository.
- `place` sở hữu place, source, spatial query và archive. Module cung cấp application read contract hẹp để `trip` xác nhận place đang hoạt động và thuộc user ID đã cho. Contract trả value/DTO, không trả Place entity. Tạo place thủ công không phụ thuộc provider.
- `trip` sở hữu trip, day, item, lifecycle, revision và itinerary/statistics. Module có thể gọi place application contract trước khi liên kết item; không import place repository/entity. Archive place vẫn giữ tham chiếu lịch sử.
- `shared` chỉ chứa lỗi API, request ID, cấu hình và hỗ trợ bảo mật dùng chung; không có entity/repository nghiệp vụ hoặc đường bỏ qua owner. `expense` tùy chọn được hoãn; nếu thêm, module đó dùng trip application contract.
- Khi có mã, mỗi feature dùng package `api`, `application`, `domain`, `infrastructure` phù hợp. Controller trao đổi DTO; application service giữ ranh giới giao dịch; infrastructure triển khai persistence trong module. Dùng constructor injection; chỉ tạo interface cho ranh giới liên module hoặc cần thay thế thật, không tạo cho mọi class.
- User ID từ principal là bắt buộc tại đầu vào application. Mọi query có owner scope; trip application service kiểm tra cả trip và place cùng owner trước khi liên kết. FK bảo đảm tham chiếu cấu trúc; đẳng thức owner giữa trip/place là bất biến ở application cho đến khi migration bổ sung constraint cụ thể.

## Phương án đã cân nhắc

- Repository dùng chung cho phép bỏ qua validation module và khiến owner scope trở thành tùy chọn.
- JPA relationship trực tiếp giữa Place và TripItem lộ entity của module khác và làm phức tạp kiểm tra owner.
- Tách microservice tạo bài toán nhất quán phân tán quá sớm so với MVP độc lập.

## Hệ quả và kiểm chứng

[Kiến trúc/ERD](../architecture.md) ánh xạ bảng dự kiến vào module. BE-030 sẽ thêm architecture test cho phụ thuộc package. BE-104 và các integration test place/trip sau này phải chứng minh cách ly owner và từ chối item liên kết chéo owner. ADR xác định ranh giới; hiện chưa có repository nghiệp vụ.
