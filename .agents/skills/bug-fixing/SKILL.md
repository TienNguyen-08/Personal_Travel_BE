---
name: bug-fixing
description: Tái hiện và sửa lỗi Java backend bằng regression test tập trung và kết quả kiểm chứng thực tế.
---

# Sửa lỗi

Theo `docs/AGENT_WORKFLOWS.md`. Ghi hành vi quan sát và mong đợi, tái hiện ở ranh giới xảy ra lỗi. Thêm regression test thất bại trước khi sửa nếu khả thi. Truy nguyên trong module sở hữu, sửa đúng nguyên nhân với phạm vi nhỏ, chạy regression test và quality gate. Báo nguyên nhân, hành vi đã đổi và kết quả test thực tế; cập nhật file review của BE task liên quan. Không mặc định lỗi đã sửa đồng nghĩa toàn bộ gate của task đạt.
