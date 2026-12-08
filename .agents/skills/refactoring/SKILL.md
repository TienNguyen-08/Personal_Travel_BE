---
name: refactoring
description: Tái cấu trúc Java backend nhưng giữ hành vi quan sát được, schema và hợp đồng API công khai.
---

# Tái cấu trúc

Theo `docs/AGENT_WORKFLOWS.md`. Nêu mục tiêu cấu trúc và các hợp đồng phải giữ. Giữ quyền sở hữu module và application interface; đơn giản hóa mã mà không thêm abstraction suy đoán. Dùng characterization/contract test khi hành vi khó nhận biết, rồi chạy test phù hợp và quality gate. Review diff về migration ngoài ý muốn, response API, quyền truy cập và coupling; ghi trong file review. Hành vi cố ý thay đổi phải được ghi thành tính năng hoặc sửa lỗi, không giấu trong refactor.
