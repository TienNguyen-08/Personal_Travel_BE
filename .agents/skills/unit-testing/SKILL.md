---
name: unit-testing
description: Thêm JUnit test tập trung cho quy tắc domain, validation, thống kê và tính lịch Java không cần hạ tầng.
---

# Kiểm thử đơn vị

Dùng JUnit 5 và assertion rõ ràng cho hành vi domain thuần. Ưu tiên biên: ngày không hợp lệ, transition bị cấm, trip rỗng/nhiều ngày, lịch chồng/tiếp giáp, duration sai và timezone. Dùng Mockito chỉ khi thật sự có cộng tác viên cần thay thế; không mock chính quy tắc cần test. Giữ fixture ngắn, xác định được và không dùng dữ liệu người dùng thật. Chạy test tập trung cùng quality gate, ghi lệnh/kết quả thực tế trong file review task.
