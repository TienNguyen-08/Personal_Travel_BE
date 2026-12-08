# Phase 1 — Upload và vòng đời job (P0)

**Mục tiêu:** Nhận media an toàn và chạy job bền qua restart/lỗi. **Đầu vào:** gate Phase 0 và baseline schema. **Đầu ra:** upload → worker sống qua restart, không truy cập chéo owner, media tạm được xóa trong SLA. Mọi mục vẫn chưa thực hiện.

## AI-101 — Upload streaming

- **Phụ thuộc:** AI-002/005. **Đầu ra:** `POST /api/v1/analyses` nhận multipart, `source_url` chỉ để tham chiếu, idempotency key, response 202 kèm job.
- **Bước làm:** giới hạn byte khi stream và tại ingress, không tin riêng Content-Length; ghi vào path riêng sinh tự động theo cách atomic, tính SHA-256, chỉ kiểm tra hình dạng URL chứ không fetch; xác thực/kiểm tra owner và lấy đồng ý xử lý AI. Chỉ commit job sau khi staging bền; lỗi phải dọn file dở.
- **Nghiệm thu:** mức 100 MB đề xuất cấu hình được; upload quá lớn/dở không để job nhận hoặc file mồ côi; cùng owner/key/input trả cùng job, input khác conflict; owner khác không suy ra nội dung. **Test:** biên streaming, URL, idempotency, auth.

## AI-102 — Kiểm tra media

- **Phụ thuộc:** AI-101. **Đầu ra:** validator signature/container/ffprobe với mã lỗi có kiểu.
- **Bước làm:** kiểm tra magic bytes, không tin extension; chạy ffprobe không nội suy shell, giới hạn CPU/thời gian/bộ nhớ/network; chỉ cho MP4/MOV/WebM và codec cấu hình; áp giới hạn 180 giây đề xuất; lưu metadata an toàn. Từ chối media hỏng, mã hóa hoặc không hỗ trợ trước Gemini.
- **Nghiệm thu:** input sai nhận 4xx/mã lỗi ổn định và được cleanup; tên file độc hại không thành lệnh; không lách duration/codec. **Test:** ma trận fixture hợp lệ và file hỏng/cắt cụt/đổi tên.

## AI-103 — State machine bền và worker

- **Phụ thuộc:** AI-005/101. **Đầu ra:** transition QUEUED → terminal, polling, claim/lease/heartbeat PostgreSQL, retry theo stage có giới hạn, phục hồi restart.
- **Bước làm:** lập transition table; tách stage, số lần thử, lease, lỗi và cleanup; claim nguyên tử, chặn ghi worker cũ bằng lease token/generation, heartbeat khi chạy; khôi phục lease hết hạn, exponential backoff chỉ cho lỗi tạm; commit kết quả idempotent.
- **Nghiệm thu:** hai worker không thể cùng commit một lease; worker cũ không ghi đè; restart tiếp tục hoặc fail an toàn; polling theo owner và không lộ path. **Test:** claim đồng thời, lease hết hạn, stale write, retry, DB restart.

## AI-104 — Cleanup và hủy

- **Phụ thuộc:** AI-103. **Đầu ra:** dọn workspace, quét file mồ côi có xét lease, trạng thái cleanup remote và `DELETE /api/v1/analyses/{id}`.
- **Bước làm:** ghi ý định cleanup trong transaction; xóa media local sau stage cần media hoặc terminal; retry xóa lỗi; chỉ quét khi không có lease hợp lệ; theo dõi riêng yêu cầu/xác nhận xóa remote; hủy hợp tác và chặn commit muộn.
- **Nghiệm thu:** thành công, thất bại, hủy, crash đều dọn media local trong SLA; remote status trung thực; xóa theo owner. **Test:** gây lỗi cleanup, race lease, orphan sweep.

## AI-105 — Ma trận lỗi vòng đời

- **Phụ thuộc:** AI-101–104. **Đầu ra:** suite tích hợp/gây lỗi và bằng chứng vận hành.
- **Bước làm:** thử media sai, biên kích thước, đầy đĩa, upload gián đoạn, submit trùng, kill process, lease hết hạn, provider lỗi tạm, hủy và hai owner; kiểm tra DB/file sau mỗi lần.
- **Nghiệm thu:** mọi job hợp lệ đã nhận tới trạng thái phục hồi được hoặc terminal; không truy cập trái phép; không media mồ côi quá SLA. **Bằng chứng:** ma trận pass/fail, thời gian, log và lỗi còn lại.

## Gate của phase

Chứng minh upload, poll, claim, restart, hủy và cleanup bằng kiểm tra filesystem/DB thật. Giữ giới hạn đầu có thể cấu hình đến khi đo được.
