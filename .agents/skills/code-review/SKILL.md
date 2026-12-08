---
name: code-review
description: Review thay đổi Java backend về tính đúng, hợp đồng, ranh giới module và bằng chứng trước khi tích hợp.
---

# Review mã nguồn

Đối chiếu diff với BE task và gate nghiệm thu. Ưu tiên lỗi cụ thể: bỏ qua owner scope, revision cũ, rollback sai, migration không tương thích, lệch API, truy vấn N+1 và test không phát hiện regression. Kiểm tra quyền sở hữu module, ranh giới giao dịch, secret và response công khai thay đổi. Ghi phát hiện theo mức độ với file/dòng và tình huống tái hiện; phân biệt lỗi đã xác nhận với rủi ro chưa kiểm chứng. Ghi vào `backend-java/docs/reviews/BE-NNN.md`. Nếu không có phát hiện, nêu phần đã xem và gate đã chạy. Chỉ review không đủ để đánh dấu task hoàn tất.
