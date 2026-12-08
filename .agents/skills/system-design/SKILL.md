---
name: system-design
description: Thiết kế ranh giới module, hợp đồng API, giao dịch và hành vi đồng thời của Java backend cho BE task.
---

# Thiết kế hệ thống

Dùng modular monolith chia theo tính năng trong `docs/BE_JAVA_MASTER_PLAN.md`. Ánh xạ yêu cầu tới module, entity/repository do module sở hữu và application interface cho lời gọi liên module. Application service đặt ranh giới giao dịch; DTO mapping nằm ở ranh giới API. Với ghi itinerary, mô tả giao thức revision chung, khóa, rollback và response 409. Quyết định kiến trúc mới cần ADR nêu quyết định, phương án cân nhắc, hệ quả và cách kiểm chứng; không thêm abstraction suy đoán. Đối chiếu thiết kế với gate task và ghi luồng kiến trúc sau task trong file review.
