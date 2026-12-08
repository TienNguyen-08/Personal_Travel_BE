# Quy trình làm việc của agent

[Kế hoạch tổng thể](BE_JAVA_MASTER_PLAN.md) xác định tiêu chí nghiệm thu BE task. `python3 scripts/task_state.py list` hiển thị trạng thái; `.agent-state/tasks.json` lưu tiến độ. Xem `python3 scripts/task_state.py --help` để biết lệnh. `start` ghi công việc đang làm, `block` cần lý do, `done` cần commit, lệnh test, kết quả, bằng chứng và [file review theo task](../backend-java/docs/reviews/TEMPLATE.md). `done` cũng đánh dấu checklist trong kế hoạch. Không hoàn thành task chỉ dựa trên mã vừa sinh ra.

## Phát triển tính năng

1. Chọn BE task kế tiếp đã đủ phụ thuộc. Đọc gate nghiệm thu, tài liệu kiến trúc và ADR liên quan. Dùng skill phân tích yêu cầu và thiết kế hệ thống khi còn quyết định về hợp đồng hoặc thiết kế.
2. Trước khi sửa, nêu hành vi, file/module ảnh hưởng, ràng buộc owner/giao dịch/đồng thời và kiểm thử. Quyết định đổi baseline cần ADR.
3. Triển khai một lát cắt hoàn chỉnh trong phạm vi task. Viết unit test cho quy tắc domain và integration test cho DB, HTTP, bảo mật hoặc đồng thời khi cần kiểm tra ranh giới thực.
4. Chạy quality gate và test riêng của task. Review diff về phạm vi, secret, quyền sở hữu và hợp đồng. Tạo `backend-java/docs/reviews/BE-NNN.md`: ghi những gì đã thực hiện, luồng kiến trúc **đã triển khai**, ranh giới module, lệnh/kết quả test thực tế, lỗi và việc còn mở. Phân biệt phần mới chỉ thiết kế.
5. Commit thay đổi, lưu bằng chứng rồi chạy `task_state.py done`. Không ghi test, benchmark hoặc phê duyệt chưa có.

## Sửa lỗi

1. Ghi hành vi quan sát và hành vi mong đợi, kèm cách tái hiện. Kiểm tra quy tắc trong kế hoạch hoặc hợp đồng đã chốt.
2. Thêm regression test tại ranh giới phát sinh lỗi khi khả thi. Truy nguyên qua controller, application service, domain và persistence của module sở hữu.
3. Sửa nguyên nhân với phạm vi nhỏ, chạy regression test và quality gate, review diff. Cập nhật review của BE task liên quan nếu sửa đổi thuộc task đó; sửa lỗi riêng không tự hoàn thành toàn bộ gate của task.

## Tái cấu trúc

1. Nêu mục tiêu cấu trúc và hành vi phải giữ nguyên. Xác định ranh giới module, API công khai và schema trước khi di chuyển mã.
2. Sửa từng bước. Giữ migration và hợp đồng bên ngoài trừ khi task yêu cầu đổi.
3. Chạy characterization/contract test phù hợp và quality gate. So sánh diff API/schema, xem coupling mới. Ghi BE task chỉ khi gate của chính task đó đã đạt; cập nhật file review.

## Agent song song và worktree

Chỉ dùng agent song song khi được cho phép và các task không có phụ thuộc chưa giải quyết hoặc xung đột file. Người điều phối giao một task, phạm vi file, tiêu chí nghiệm thu và worktree Git riêng cho từng agent. `codex --worktree -C .` hoặc VS Code worktree task có thể tạo phiên riêng khi Git đã có commit đầu. Agent báo file đổi, test, kết quả, commit và vấn đề mở. Người điều phối review, tích hợp lần lượt, chạy lại gate đầy đủ rồi cập nhật trạng thái. Tránh cùng sửa `AGENTS.md`, migration chung, build file và `.agent-state/tasks.json`.

## Gate tự động và CI/CD

`bash scripts/quality_gate.sh` kiểm tra cấu hình agent, file review của task đã hoàn tất, unit test cho review gate và `./gradlew clean check` khi có wrapper. Nếu chưa có wrapper, bước Java được báo là bỏ qua. GitHub Actions chạy cùng lệnh trên push/pull request với JDK 21. Workflow chỉ build Docker image nếu có `backend-java/Dockerfile`; không push/deploy vì chưa chọn registry hoặc môi trường triển khai. Chỉ thêm triển khai sau khi xác định đích, credential, rollback và release gate. Kết quả local chỉ chứng minh môi trường local; chỉ báo CI qua khi có run GitHub thực tế.
