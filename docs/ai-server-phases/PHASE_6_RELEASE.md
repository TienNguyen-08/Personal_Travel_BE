# Phase 6 — Đánh giá và phát hành (P1)

**Mục tiêu:** Đo chất lượng/an toàn vận hành rồi quyết định phát hành theo bằng chứng. **Đầu vào:** gate Phase 0–5, ngân sách và owner đã chốt. **Đầu ra:** test bảo mật/cleanup trọng yếu qua, owner chấp nhận chất lượng/chi phí, giới hạn và phục hồi được ghi. Mọi mục vẫn chưa thực hiện.

## AI-601 — Dataset đánh giá holdout

- **Phụ thuộc:** AI-205/305/404. **Đầu ra:** 50 video có quyền dùng, được người gán nhãn, chia tuning/holdout.
- **Bước làm:** theo tỷ lệ master plan (15 quán cà phê, 10 nhà hàng, 10 điểm tham quan, 5 nhiều place, 5 không place, 5 khó/mơ hồ); gán Place ID, timestamp bằng chứng, chủ đề, độ không chắc; đóng băng holdout, ghi nguồn/quyền; thêm fixture giả cho upload sai/bảo mật.
- **Nghiệm thu:** không rò mẫu giữa tuning/holdout; nhãn review được; manifest ghi quyền và version model/prompt. **Bằng chứng:** manifest và review nhãn.

## AI-602 — Đo chất lượng, latency, chi phí và cleanup

- **Phụ thuộc:** AI-601. **Đầu ra:** báo cáo tái lập được với số đếm gốc và giới hạn độ tin cậy.
- **Bước làm:** đo tỷ lệ job terminal, recall trích xuất, precision/coverage auto-match, false positive ở video không place, Recall@5, p50/p95, token/Maps call/chi phí mỗi video, peak disk và cleanup local/remote; báo mẫu số toàn input và điều kiện riêng.
- **Nghiệm thu:** so mục tiêu master plan (terminal >=95%, auto-match đúng >=90%, no-place false positive <=5%, cleanup local 100% trong SLA, không test trái quyền nào thành công); thống nhất ngưỡng chưa đạt với owner sau baseline. **Bằng chứng:** lệnh, hash dataset, output gốc và báo cáo.

## AI-603 — Tăng cường bảo mật/vận hành

- **Phụ thuộc:** AI-602 và toàn bộ đường bảo mật/cleanup trước. **Đầu ra:** quota/rate policy, retention log, kiểm soát backup/xóa và abuse test.
- **Bước làm:** kiểm tra TLS/secret, giới hạn byte ở ingress/application, quota theo owner, trần chi phí provider, cách ly FFmpeg, retention log 30 ngày đề xuất đã che dữ liệu, loại media thô khỏi backup, xóa record/vector suy ra và đối soát cleanup; test ranh giới quyền và gây lỗi.
- **Nghiệm thu:** lỗi nghiêm trọng đã đóng; owner isolation/deletion suite qua; backup/restore không chứa media nhưng giữ metadata phục hồi được. **Bằng chứng:** ma trận test bảo mật và review cấu hình.

## AI-604 — Triển khai, phục hồi và quyết định go/no-go

- **Phụ thuộc:** AI-602/603. **Đầu ra:** hướng dẫn triển khai, runbook, test phục hồi và báo cáo quyết định có xác nhận.
- **Bước làm:** ghi setup env/secret, migration, khởi/dừng, readiness, scale/concurrency, giám sát/cảnh báo, lease treo, provider outage, cleanup backlog, restore/rollback; diễn tập worker crash/DB restore, kiểm tra idempotency/cleanup; liệt kê giới hạn provider/policy/chất lượng/chi phí còn mở.
- **Nghiệm thu:** triển khai mới và phục hồi qua với thời gian ghi lại; owner ghi go/no-go theo số đo và blocker đã chấp nhận. **Bằng chứng:** runbook, log diễn tập và quyết định.

## Gate của phase

Chỉ phát hành sau khi test bảo mật/cleanup quan trọng qua và owner chấp nhận chất lượng/chi phí đã đo. Xóa provider chưa xác nhận phải ghi pending/failed, không ghi hoàn tất.
