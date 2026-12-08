---
name: feature-development
description: Thực hiện BE task Java backend từ tiêu chí nghiệm thu đến triển khai, test, review và bằng chứng.
---

# Phát triển tính năng

Theo quy trình tính năng trong `docs/AGENT_WORKFLOWS.md`. Chọn BE task đã đủ phụ thuộc và đọc gate của phase. Trước khi sửa, xác định hành vi và file ảnh hưởng. Chỉ dùng skill yêu cầu, thiết kế, phát triển, DB và test khi đúng mối quan tâm của task. Triển khai lát cắt hoàn chỉnh, chạy `bash scripts/quality_gate.sh` và test liên quan, review diff, tạo `backend-java/docs/reviews/BE-NNN.md` với luồng kiến trúc và kết quả test thực tế. `task_state.py done` cần commit, bằng chứng và file review; nếu thiếu thì giữ task đang làm.
