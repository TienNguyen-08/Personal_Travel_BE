# Personal Travel Planner — Java backend

Mã nguồn Spring Boot nằm trong [backend-java](backend-java). [Kế hoạch Java](docs/BE_JAVA_MASTER_PLAN.md) xác định các task còn lại; [bối cảnh dự án](docs/PROJECT_CONTEXT.md) tóm tắt trạng thái. [Kiến trúc và ERD dự kiến](backend-java/docs/architecture.md) ghi ranh giới module và quyền sở hữu dữ liệu.

## Chạy backend tại máy local

Xem [runbook local](backend-java/docs/local-runbook.md) để biết điều kiện cài đặt, kiểm chứng, dừng và xử lý lỗi. PostgreSQL 16/PostGIS chạy trong Docker; ứng dụng chạy trên máy host. Gradle Wrapper sẽ tải Gradle 8.14.6 khi dùng lần đầu.

```sh
cd backend-java
cp .env.example .env
chmod 600 .env
printf 'DB_PASSWORD=%s\n' "$(openssl rand -hex 24)" >> .env
docker compose up -d --wait db
set -a; . ./.env; set +a
./gradlew clean check
./gradlew bootRun --args='--spring.profiles.active=local'
```

Kiểm tra `http://localhost:8080/actuator/health`. Profile `local` đọc `DB_NAME`, `DB_USER`, `DB_PASSWORD` và `DB_HOST`/`DB_PORT` tùy chọn. Git bỏ qua `.env`. Docker Compose tự đọc file này; lệnh export ở trên đưa cùng giá trị vào Spring Boot. Khi khởi động, Flyway chạy migration và Hibernate dùng `ddl-auto=validate`. `docker compose down` dừng DB nhưng giữ volume.

Từ `backend-java/`, chạy `bash scripts/check_fresh_db.sh` để kiểm tra BE-002 trên DB và volume dùng một lần. Script kiểm tra Flyway V1, PostGIS và JPA rồi dọn DB. Cần Docker và JDK 21. `./gradlew clean check` cũng cần Docker vì Testcontainers khởi tạo PostGIS dùng một lần, chạy migration, kiểm tra Hibernate và truy vấn không gian. Báo cáo JaCoCo HTML/XML nằm trong `backend-java/build/reports/jacoco/test/`.

## Lệnh làm việc

```sh
codex -C .
python3 scripts/task_state.py list
bash scripts/quality_gate.sh
```

Trong VS Code, dùng **Tasks: Run Task** rồi chọn task `Codex:` hoặc `Quality gate` trong [.vscode/tasks.json](.vscode/tasks.json). CLI Codex có sẵn ở môi trường hiện tại; ở máy khác cần cài hoặc thêm vào `PATH`. Lệnh shell `code` của VS Code là tùy chọn.

Các skill của repository nằm trong [.agents/skills](.agents/skills). [Quy trình agent](docs/AGENT_WORKFLOWS.md) giải thích trạng thái task, worktree, quality gate và CI. Mỗi BE task có [file review riêng](backend-java/docs/reviews/TEMPLATE.md) ghi thay đổi, luồng kiến trúc và kết quả test. GitHub Actions chạy khi có push hoặc pull request lên GitHub, dùng JDK 21, chạy `bash scripts/quality_gate.sh` và tải artifact test/coverage. Kết quả chạy local không chứng minh CI hosted đã qua.
