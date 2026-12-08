# Phase 0 — Nền tảng và kiểm tra khả thi (P0)

**Mục tiêu:** Chứng minh stack và provider trả phí khả thi trước khi xây pipeline đầy đủ. **Đầu vào:** đã review master plan, biết nơi đặt repository và media mẫu được phép. **Đầu ra:** stack local chạy, phân tích video thật đại diện thành công, giới hạn/chi phí/điều khoản được ghi. Mọi mục vẫn chưa thực hiện.

## AI-001 — Repository và baseline chất lượng

- **Phụ thuộc:** không. **Đầu ra:** cấu trúc `ai-server-python/` theo master plan, Python 3.12 với dependency runtime/dev ghim phiên bản và chiến lược lock, README, `.env.example`, pytest, lint/type check, CI job.
- **Bước làm:** tạo entry point FastAPI/worker và package domain/application/infrastructure; cấu hình import, format, độ nghiêm lint/type và test discovery; thêm smoke test tối thiểu, lệnh setup tái lập được. Không commit secret/video fixture.
- **Nghiệm thu:** checkout sạch cài được theo lệnh tài liệu; lint, type check, smoke test qua; CI chạy cùng kiểm tra. **Bằng chứng:** dependency lock, output lệnh, CI run.

## AI-002 — Baseline triển khai local

- **Phụ thuộc:** AI-001. **Đầu ra:** Dockerfile/Compose cho API, worker, PostgreSQL 16 + pgvector, private shared temporary volume và DB role riêng.
- **Bước làm:** thêm `/health/live` cho process và `/health/ready` cho dependency; cấu hình quyền volume, giới hạn tài nguyên, biến môi trường; xác nhận API/worker cùng dùng workspace và DB riêng tư mà không lộ media.
- **Nghiệm thu:** `docker compose up` healthy từ volume sạch; restart giữ DB; DB lỗi làm readiness fail. **Test/bằng chứng:** Compose smoke, log, health response.

## AI-003 — Spike Gemini đa phương thức

- **Phụ thuộc:** AI-001, quyền dùng mẫu và credential. **Đầu ra:** script spike opt-in, 5–10 video ngắn được phép, số đo và ADR chọn model.
- **Bước làm:** thử tiếng Việt/Anh, chữ trong hình, video im lặng/nhiều place; yêu cầu JSON có cấu trúc; ghi cách upload, format/kích thước hỗ trợ, latency, token/media billing, lỗi và hành vi xóa file remote. Kiểm tra API thật sự xác nhận xóa đến mức nào; không log nội dung thô.
- **Nghiệm thu:** ít nhất một video thật cho kết quả có cấu trúc dùng được; ghi giới hạn, chi phí mỗi mẫu, kiểu lỗi và ý nghĩa xóa. Nếu không khả thi, ghi blocker và dừng mở rộng. **Bằng chứng:** mẫu kết quả đã che dữ liệu, số đo, nguồn provider và ADR.

## AI-004 — Khả thi Maps và embedding

- **Phụ thuộc:** credential, billing và review policy. **Đầu ra:** quyết định field mask/attribution/retention Places và ADR model/dimension embedding.
- **Bước làm:** thử Text Search/Place Details với ví dụ được phép; ghi field tính phí, quota/timeout, cách giữ Google Place ID và attribution; thử embedding model trên summary đại diện; ghi dimension, normalization, cách đổi model và quyền đưa nội dung bên thứ ba vào embedding.
- **Nghiệm thu:** account truy cập được, lấy đủ field cần, ghi ràng buộc retention, chọn một embedding baseline. **Bằng chứng:** request/response đã che dữ liệu, chi phí và ghi chú policy.

## AI-005 — Dữ liệu đầu và job repository

- **Phụ thuộc:** AI-001/002, quyết định model từ AI-003/004 khi liên quan. **Đầu ra:** Alembic migration đầu, SQLAlchemy model/repository, tài liệu env và ADR.
- **Bước làm:** tạo bảng job/source/cleanup với UUID/UTC, unique idempotency theo owner, index status/lease, FK; thêm migration upgrade/downgrade và repository transaction; chừa field version cho analysis/vector sau mà không đoán dimension.
- **Nghiệm thu:** DB sạch migrate/rollback trong test; idempotency trùng trong cùng scope bị từ chối; job/lease query dùng index. **Bằng chứng:** migration test, schema dump/EXPLAIN, ADR.

## Gate của phase

Chạy từ checkout sạch; ghi phiên bản, lệnh, kết quả video thật thành công, chi phí/giới hạn provider và quyết định còn mở. Chỉ đi tiếp khi hiểu tính khả thi video và cách xóa remote. Không gọi giá trị mặc định đề xuất là giới hạn provider đã kiểm chứng.
