# Hướng dẫn làm việc trong repository

## Phạm vi dự án

Repository hiện có kế hoạch và skeleton Java backend; các tính năng nghiệp vụ chưa được triển khai. Mục tiêu đang thực hiện là Java backend độc lập trong [kế hoạch tổng thể](docs/BE_JAVA_MASTER_PLAN.md). Theo [thứ tự phụ thuộc](docs/BE_JAVA_IMPLEMENTATION_TASKS.md) và [bản đồ dự án](docs/PROJECT_CONTEXT.md). Kế hoạch AI server là công việc tương lai, tách biệt; không đưa phụ thuộc AI vào Java MVP.

## Trước khi thay đổi một BE task

1. Đọc task, gate của phase trong kế hoạch tổng thể và ADR liên quan.
2. Chạy `python3 scripts/task_state.py show BE-NNN`; xác định file ảnh hưởng, quy tắc sở hữu dữ liệu và kiểm thử nghiệm thu.
3. Mỗi thay đổi tập trung vào một BE task, trừ phần dùng chung nhỏ bắt buộc bởi phụ thuộc. Quyết định làm thay đổi baseline phải có ADR.
4. Dùng skill phù hợp trong `.agents/skills/`.
5. Tạo `backend-java/docs/reviews/BE-NNN.md` theo [mẫu review](backend-java/docs/reviews/TEMPLATE.md), ghi thay đổi thực tế, luồng kiến trúc sau task, lệnh/kết quả kiểm thử và rủi ro. Phải có file này trước khi đánh dấu task hoàn tất.

## Quy tắc triển khai

- Java MVP dùng Java 21, Spring Boot 3.x, Gradle Wrapper, PostgreSQL 16/PostGIS, Flyway và modular monolith chia theo tính năng. Phiên bản tương thích cụ thể được ghi trong BE-001.
- Entity và repository của module chỉ thuộc module đó. Gọi liên module qua interface ở tầng application. Controller trao đổi DTO; application service quản lý giao dịch.
- Mọi truy vấn tài nguyên phải giới hạn theo owner. Mọi ghi itinerary dùng chung một giao thức revision. Luôn hỗ trợ tạo place thủ công, không phụ thuộc API bên ngoài.
- Không thêm mật khẩu mặc định, secret được commit, endpoint AI suy đoán trước, Redis, Kafka hoặc vector database vào Java MVP.
- Không tuyên bố BE task, kỹ năng OJT, benchmark, test, commit hoặc phê duyệt mentor khi thiếu bằng chứng thực tế.

## Kiểm chứng và trạng thái

Chạy `bash scripts/quality_gate.sh`. Khi có `backend-java/gradlew`, lệnh này cũng chạy `./gradlew clean check`. Bổ sung test tập trung cho hành vi thay đổi, báo lệnh và kết quả thực tế. Chỉ đánh dấu hoàn tất sau khi tiêu chí nghiệm thu đạt, có commit và file review; `task_state.py done` lưu bằng chứng và cập nhật checklist trong kế hoạch tổng thể.

## Phối hợp

Theo [quy trình agent](docs/AGENT_WORKFLOWS.md) cho tính năng, sửa lỗi, tái cấu trúc, review, worktree và bàn giao. Chỉ giao task độc lập khi người dùng hoặc hướng dẫn hiện hành cho phép chạy agent song song. Mỗi agent cần worktree và phạm vi file riêng; người điều phối kiểm chứng rồi tích hợp. Không tự động merge, push, deploy hoặc publish.
