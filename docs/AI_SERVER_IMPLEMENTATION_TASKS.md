# AI server — kế hoạch task triển khai

**Trạng thái:** Chỉ là kế hoạch. [Kế hoạch tổng thể AI](AI_SERVER_MASTER_PLAN.md) là nguồn phạm vi, kiến trúc và gate. Tài liệu này không đánh dấu task nào đã hoàn tất.

Làm từng AI-xxx task. Trước mỗi task, đọc master plan, ADR liên quan và source hiện có. Ghi lệnh/kết quả thực, commit và blocker vào nhật ký. Không âm thầm đổi provider, schema contract hay retention. Test provider trả phí cần fixture được phép và ngân sách chi phí tường minh.

| Phase | Kế hoạch | Gate kết thúc |
| --- | --- | --- |
| 0 — Nền tảng và khả thi | [Phase 0](ai-server-phases/PHASE_0_FOUNDATION.md) | Stack local chạy; spike video thật và ràng buộc provider được ghi |
| 1 — Upload và vòng đời job | [Phase 1](ai-server-phases/PHASE_1_UPLOAD_JOBS.md) | Upload/worker sống qua restart; cleanup và owner đã chứng minh |
| 2 — Trích xuất đa phương thức | [Phase 2](ai-server-phases/PHASE_2_MULTIMODAL.md) | Trích xuất có bằng chứng và cleanup media đã kiểm chứng |
| 3 — Đối soát Google Places | [Phase 3](ai-server-phases/PHASE_3_PLACES.md) | Đo chất lượng ứng viên; ca mơ hồ được review; không bịa Maps data |
| 4 — Lưu trữ và tìm vector | [Phase 4](ai-server-phases/PHASE_4_SEARCH.md) | Tìm kết quả đúng owner và xóa dữ liệu hiệu lực |
| 5 — Tích hợp Java và OJT | [Phase 5](ai-server-phases/PHASE_5_INTEGRATION.md) | Submit liên dịch vụ, lấy kết quả, import place đã xác nhận |
| 6 — Đánh giá/phát hành | [Phase 6](ai-server-phases/PHASE_6_RELEASE.md) | Gate bảo mật/cleanup/chất lượng với bằng chứng quyết định phát hành |

## Quy tắc xuyên phase

- Phụ thuộc trong từng kế hoạch là tối thiểu. Gate phase phải qua trước khi tuyên bố phase hoàn tất; spike được phép chạy sớm nhưng không suy ra phase đã xong.
- Mọi endpoint ngoài health tối thiểu cần xác thực và owner scope khi triển khai. Mỗi service sở hữu database riêng, kể cả khi cùng PostgreSQL instance.
- Media, transcript và provider data tuân theo retention trong master plan. Xóa media local sau bước cần media; theo dõi xóa remote đến khi xác nhận hoặc ghi thất bại.
- Chỉ trả kết quả một phần khi có cảnh báo rõ và field thiếu là null. Job state, processing stage và cleanup state tách biệt.
- Bằng chứng hoàn thành task: tham chiếu triển khai, kết quả test thực, cập nhật hợp đồng/tài liệu, review bảo mật/cleanup và xác nhận reviewer. Ghi thất bại trung thực.

## Nhật ký tiến độ

| Ngày | Task | Trạng thái | Commit/bằng chứng | Test và kết quả | Blocker/bước tiếp |
| --- | --- | --- | --- | --- | --- |
| — | — | Chưa làm | — | Chưa chạy | Bắt đầu AI-001 và AI-003 |
