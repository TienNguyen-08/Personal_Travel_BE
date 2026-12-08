# Phase 4 — Lưu trữ và tìm kiếm vector (P1)

**Mục tiêu:** Lưu thông tin suy ra được phép và truy hồi bằng semantic search theo owner. **Đầu vào:** checkpoint Phase 2, hợp đồng kết quả Phase 3 và ADR embedding. **Đầu ra:** độ liên quan được đo, owner cách ly, analysis đã xóa không xuất hiện. Mọi mục vẫn chưa thực hiện.

## AI-401 — Schema analysis cuối

- **Phụ thuộc:** AI-005/203/303. **Đầu ra:** migration analysis/place/match có version và constraint.
- **Bước làm:** UUID FK, UTC timestamp, owner của source/version, evidence JSON schema, unique/index; tách job status với result/cleanup status; backfill/migrate checkpoint cũ an toàn; định nghĩa cascade deletion và retention.
- **Nghiệm thu:** migration qua trên DB rỗng và có dữ liệu; tổ hợp FK/version/owner sai bị từ chối; rollback được ghi. **Test:** migration và repository integration test.

## AI-402 — Embedding provider

- **Phụ thuộc:** AI-004/401. **Đầu ra:** port `EmbeddingProvider` và một summary vector mỗi analysis, có model/dimension/input version.
- **Bước làm:** chỉ tạo input từ summary/tag suy ra được phép; loại nội dung Google Places nếu chưa được cho phép; kiểm tra dimension và giá trị hữu hạn; retry/upsert idempotent, job re-embedding khi đổi model; nếu provider lỗi thì cảnh báo nhưng giữ analysis dùng được.
- **Nghiệm thu:** dimension sai bị từ chối; chạy lại không tạo vector trùng; vector ghi input/model version. **Test:** mock provider, DB vector, lỗi.

## AI-403 — Search API có owner scope

- **Phụ thuộc:** AI-402. **Đầu ra:** `POST /api/v1/search` với câu hỏi tự nhiên, filter category/vùng và pagination ổn định.
- **Bước làm:** xác thực/gắn owner trước query vector; embed query bằng model tương thích; ban đầu cosine search chính xác; định nghĩa tie-break, token/offset phân trang, response và fallback/cảnh báo khi thiếu vector; che query trong log.
- **Nghiệm thu:** không trả hàng owner khác kể cả filter/pagination; query rỗng/sai nhận lỗi ổn định; kết quả trỏ analysis có quyền xem. **Test:** PostgreSQL/pgvector integration test nhiều owner.

## AI-404 — Benchmark, re-embedding và xóa

- **Phụ thuộc:** AI-403. **Đầu ra:** baseline latency/Recall@5 của exact search, quyết định index và test xóa.
- **Bước làm:** chạy query có nhãn trên corpus cỡ đại diện; ghi query plan và p50/p95; chỉ thêm HNSW khi số đo chứng minh cần và ghi tradeoff build/recall; re-embed với hai version và chuyển atomic; xóa analysis phải xóa vector/reference search.
- **Nghiệm thu:** plan đạt mục tiêu latency đã chốt; re-embedding không trộn dimension; nội dung xóa biến mất ngay sau commit. **Bằng chứng:** dataset benchmark, query plan, kết quả xóa.

## Gate của phase

Review độ liên quan, latency, tương thích model/dimension và quyền dùng input thực tế. Chốt ngưỡng search release theo baseline đo được.
