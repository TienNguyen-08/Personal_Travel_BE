# Phase 5 — Tích hợp Java và OJT (P1)

**Mục tiêu:** Kết nối hai service qua HTTP có version, mỗi service sở hữu DB riêng. **Đầu vào:** hợp đồng AI result/place ổn định và Java backend sẵn sàng. **Đầu ra:** Java submit, poll, lấy kết quả, import place đã xác nhận mà không đọc bảng AI. Mọi mục vẫn chưa thực hiện.

## AI-501 — Chốt contract và mock fixture

- **Phụ thuộc:** AI-101/103/303/403. **Đầu ra:** `AI_SERVER_API_CONTRACT.md`, OpenAPI, request/response mẫu, mock server fixture.
- **Bước làm:** định nghĩa auth/owner propagation, idempotency key, submit 202, polling state, 409 chưa sẵn sàng, cảnh báo kết quả một phần, xác nhận, retry, xóa, search, correlation ID và mã lỗi; version schema/quy tắc tương thích; review với bên Java.
- **Nghiệm thu:** OpenAPI sinh ra hợp lệ; Java consumer test qua với mock; thể hiện mọi ca nullable/partial. **Bằng chứng:** review contract và fixture.

## AI-502 — Xác thực service và tracing

- **Phụ thuộc:** AI-501. **Đầu ra:** lời gọi service-to-service được xác thực và phân quyền owner.
- **Bước làm:** chọn token/mTLS topology có tài liệu; kiểm tra issuer/audience/expiry hoặc chứng thư; chỉ tin owner từ Java service đã xác thực; truyền/tạo correlation ID, che credential/PII; bảo vệ mọi endpoint ngoài health và dùng scope tối thiểu.
- **Nghiệm thu:** thiếu quyền, sai owner, credential hết hạn hoặc owner giả đều thất bại; trace ID nối hai log mà không lộ secret. **Test:** ma trận 401/403.

## AI-503 — Java adapter submit/status/result

- **Phụ thuộc:** AI-501/502 và Java project sẵn sàng. **Đầu ra:** Java client adapter/tích hợp; chỉ cấp direct-upload authorization nếu topology cần.
- **Bước làm:** map lỗi/state AI sang Java DTO; deadline/retry idempotent; chuyển consent và owner context; hỗ trợ stream file hoặc direct-upload token ngắn hạn đã chấp thuận; xử lý version response rõ ràng.
- **Nghiệm thu:** Java submit video được phép và hiển thị status/result; timeout/retry không tạo job trùng; request chéo owner thất bại. **Test:** mock contract và tích hợp hai service chạy thật.

## AI-504 — Import place đã xác nhận

- **Phụ thuộc:** AI-303/503 và Java Place Repository. **Đầu ra:** Java import idempotent bằng Google Place ID đã xác nhận và tham chiếu analysis nguồn.
- **Bước làm:** định nghĩa import command/unique key; kiểm tra xác nhận và owner; transaction Place/PlaceSource nằm trong Java; xử lý gửi lặp hoặc analysis thiếu/đã xóa; không có transaction xuyên DB hoặc query thẳng bảng AI.
- **Nghiệm thu:** retry chỉ tạo một place/reference; import đồng thời nhất quán; không import ứng viên chưa xác nhận. **Test:** Java transaction/concurrency integration test.

## AI-505 — Đầu-cuối liên dịch vụ và bằng chứng OJT

- **Phụ thuộc:** AI-501–504. **Đầu ra:** báo cáo E2E và bằng chứng OJT sẵn cho mentor.
- **Bước làm:** chạy submit → poll → result → review/confirm → import Java, cùng timeout, trùng, không quyền và xóa; lưu sơ đồ, tham chiếu mã, migration, test, commit, kết quả thật và mentor sign-off cho ít nhất năm Java task/kỹ năng khác nhau theo master plan mục 10.
- **Nghiệm thu:** luồng user hoàn chỉnh không đọc bảng dùng chung; năm task Java có bằng chứng và mentor xác nhận. **Bằng chứng:** E2E run, hồ sơ OJT, sign-off.

## Gate của phase

Review tương thích contract và DB sở hữu độc lập. Nếu chọn direct upload, ghi lifetime, scope và tính dùng một lần của token trước khi triển khai.
