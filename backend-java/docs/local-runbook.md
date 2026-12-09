# Runbook Java backend tại máy local

Runbook mô tả service sau BE-105: Spring Boot health, PostgreSQL 16/PostGIS, Flyway V1–V3, bootstrap user, auth API và CRUD user local. Place và trip endpoint vẫn là công việc dự kiến.

## Điều kiện cần

- JDK 21 có sẵn cho Gradle (`java -version` hoặc `JAVA_HOME`).
- Docker daemon và Docker Compose đang chạy. Trên Apple Silicon, image PostGIS cố định chạy bằng emulation amd64.
- Python 3 cho kiểm tra cấu hình repository; `openssl` để tạo mật khẩu DB local ngẫu nhiên.
- Cổng host 8080 và 5432 còn trống; có thể đặt `DB_PORT` khác trong `.env` được Git bỏ qua.

## Khởi động từ checkout

Từ root repository:

```sh
cd backend-java
cp .env.example .env
chmod 600 .env
printf 'DB_PASSWORD=%s\n' "$(openssl rand -hex 24)" >> .env
docker compose up -d --wait db
set -a
. ./.env
set +a
umask 077
openssl rand -base64 24 > .env.bootstrap-password
export APP_BOOTSTRAP_LOGIN=owner@example.com
export APP_BOOTSTRAP_PASSWORD_FILE="$(pwd)/.env.bootstrap-password"
./gradlew bootRun --args='--spring.profiles.active=local'
```

Shell export đưa cùng giá trị `DB_*` cho Spring Boot; Compose tự đọc `.env`. `APP_BOOTSTRAP_LOGIN` và đường dẫn tuyệt đối `APP_BOOTSTRAP_PASSWORD_FILE` phải được đặt cùng nhau; file mật khẩu được tạo với quyền truy cập chỉ cho chủ sở hữu và Git bỏ qua `.env.*`. Chỉ lần khởi động đầu tiên với DB trống tạo user; khởi động lại với cùng login không đổi mật khẩu, còn login khác sẽ làm khởi động thất bại. Giữ file mật khẩu ở nơi an toàn để dùng khi đăng nhập. Có thể bỏ cả hai biến bootstrap khi khởi động lại. Giữ tiến trình Gradle chạy; ở shell khác, chạy `curl -f http://localhost:8080/actuator/health`. Response healthy xác nhận ứng dụng đã khởi động. Flyway áp dụng V1/V2 trên DB mới, Hibernate validate schema. Không dán secret vào issue.

Để kiểm tra auth, lấy CSRF token bằng `GET /api/v1/auth/csrf` cùng cookie session rồi gửi token đó khi `POST /api/v1/auth/login`. Sau login phải lấy token mới. Xem [hợp đồng auth](auth-api.md) để biết response, cookie, timeout và CORS; [CRUD user local](user-management-api.md) ghi các route admin. Mặc định không cho phép cross-origin; nếu frontend local chạy ở origin khác, đặt `APP_ALLOWED_ORIGINS` bằng origin chính xác trước khi khởi động. Khi dùng TLS, đặt `APP_SESSION_COOKIE_SECURE=true`.

Để xem dữ liệu user đã lưu trong DB local mà không in hash/mật khẩu:

```sh
cd backend-java
docker compose exec -T db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT login, is_admin FROM users ORDER BY login;"'
```

DB local hiện được cấu hình trong file `.env` bị Git bỏ qua. Nếu `DB_PORT` trong `.env` bị chiếm, chọn cổng host khác và dùng cùng giá trị khi chạy Spring Boot; không cần xóa volume. Không tạo lại file mật khẩu bootstrap khi dùng DB đã có user, vì bootstrap lặp không đổi mật khẩu hiện tại.

## Kiểm chứng và dừng

Từ root repository, khi Docker đang chạy:

```sh
bash scripts/quality_gate.sh
```

Lệnh kiểm tra cấu hình agent, file review BE task đã hoàn tất, test review gate và `./gradlew clean check`, gồm Testcontainers PostGIS và JaCoCo. Để kiểm tra DB Compose **mới, dùng một lần**, chạy `bash backend-java/scripts/check_fresh_db.sh`; script tự tạo và xóa container/volume của nó.

Dừng `bootRun` bằng Ctrl-C. Trong `backend-java/`, `docker compose down` dừng DB local nhưng giữ named volume. `docker compose down -v` xóa volume DB local; chỉ dùng khi chủ động reset dữ liệu thử nghiệm. Nếu DB local được khởi tạo với mật khẩu khác, dùng lại `.env` cũ hoặc chủ động reset volume.

## Ranh giới hiện tại và xử lý lỗi

Profile `test` tắt DB autoconfiguration và bootstrap bean cho context test không cần Docker. Profile `local` cần `DB_NAME`, `DB_USER`, `DB_PASSWORD`; `DB_HOST` mặc định `localhost` và `DB_PORT` mặc định 5432. Không kỳ vọng API cần DB hoạt động khi chạy thiếu profile `local`. Compose healthcheck thất bại thường do Docker chưa chạy, cổng bị chiếm hoặc `.env` thiếu giá trị. Ứng dụng không kết nối được DB thường do shell chưa export `.env` hoặc volume DB giữ credential từ `.env` cũ.
