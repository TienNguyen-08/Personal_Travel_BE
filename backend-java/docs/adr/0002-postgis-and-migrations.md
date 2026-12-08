# ADR 0002: PostGIS local và baseline migration

Trạng thái: Đã chấp nhận cho BE-002 (2026-12-03)

## Bối cảnh

BE-002 cần PostgreSQL 16/PostGIS có thể dựng lại, credential ngoài mã nguồn, Flyway migration và Hibernate schema validation. Bảng domain thuộc các task sau.

## Quyết định

- Dùng image `postgis/postgis:16-3.7` trong Docker Compose. Image upstream hỗ trợ `amd64`; đặt `platform: linux/amd64` để máy Apple Silicon dùng emulation. Named volume giữ dữ liệu local giữa các lần khởi động.
- Chỉ bind PostgreSQL vào `127.0.0.1`. Đọc tên DB, user, password và cổng host từ `.env` được Git bỏ qua; không commit mật khẩu dùng được. Profile `local` của ứng dụng đọc cùng biến môi trường.
- Context test BE-001 tiếp tục độc lập với Docker qua profile `test`. Một integration test riêng chạy với Compose project/volume mới, dùng một lần.
- Flyway quản lý thay đổi schema. V1 bật PostGIS theo cách idempotent vì image có thể khởi tạo sẵn extension. Đặt Hibernate `ddl-auto=validate`; BE-002 chưa tạo entity hoặc bảng nghiệp vụ.

## Kiểm chứng

Chạy `bash scripts/quality_gate.sh` ở root, rồi `bash scripts/check_fresh_db.sh` trong `backend-java/`. Lệnh thứ hai phải xác nhận Flyway V1, hàm PostGIS và JPA entity manager factory khởi động ở chế độ validate.

## Nguồn tham khảo

- [Tài liệu Docker image PostGIS](https://github.com/postgis/docker-postgis)
- [Tài liệu khởi tạo DB Spring Boot 3.5](https://docs.spring.io/spring-boot/3.5/how-to/data-initialization.html)
