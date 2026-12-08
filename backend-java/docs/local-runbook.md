# Runbook Java backend tại máy local

Runbook mô tả service sau BE-005: Spring Boot health, PostgreSQL 16/PostGIS, Flyway V1 và Hibernate validation. Auth, place và trip endpoint vẫn là công việc dự kiến.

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
./gradlew bootRun --args='--spring.profiles.active=local'
```

Shell export đưa cùng giá trị `DB_*` cho Spring Boot; Compose tự đọc `.env`. Giữ tiến trình Gradle chạy; ở shell khác, chạy `curl -f http://localhost:8080/actuator/health`. Response healthy xác nhận ứng dụng đã khởi động. Flyway áp dụng V1 trên DB mới, Hibernate validate schema. Git bỏ qua `.env` chứa secret local đã sinh; không dán nội dung file vào issue.

## Kiểm chứng và dừng

Từ root repository, khi Docker đang chạy:

```sh
bash scripts/quality_gate.sh
```

Lệnh kiểm tra cấu hình agent, file review BE task đã hoàn tất, test review gate và `./gradlew clean check`, gồm Testcontainers PostGIS và JaCoCo. Để kiểm tra DB Compose **mới, dùng một lần**, chạy `bash backend-java/scripts/check_fresh_db.sh`; script tự tạo và xóa container/volume của nó.

Dừng `bootRun` bằng Ctrl-C. Trong `backend-java/`, `docker compose down` dừng DB local nhưng giữ named volume. `docker compose down -v` xóa volume DB local; chỉ dùng khi chủ động reset dữ liệu thử nghiệm. Nếu DB local được khởi tạo với mật khẩu khác, dùng lại `.env` cũ hoặc chủ động reset volume.

## Ranh giới hiện tại và xử lý lỗi

Profile `test` tắt DB autoconfiguration cho context test không cần Docker. Profile `local` cần `DB_NAME`, `DB_USER`, `DB_PASSWORD`; `DB_HOST` mặc định `localhost` và `DB_PORT` mặc định 5432. Không kỳ vọng API cần DB hoạt động khi chạy thiếu profile `local`. Compose healthcheck thất bại thường do Docker chưa chạy, cổng bị chiếm hoặc `.env` thiếu giá trị. Ứng dụng không kết nối được DB thường do shell chưa export `.env` hoặc volume DB giữ credential từ `.env` cũ.
