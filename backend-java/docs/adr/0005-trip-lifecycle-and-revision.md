# ADR 0005: Vòng đời trip và một giao thức revision

Trạng thái: Đã chấp nhận cho BE-005 (2026-12-08)

## Bối cảnh

Thứ tự itinerary, ngày, item và status có thể bị nhiều request sửa đồng thời. Kế hoạch yêu cầu ghi cũ phải thất bại thay vì ghi đè âm thầm; quy tắc sửa terminal state cần chốt trước khi triển khai trip.

## Quyết định

- Trip bắt đầu ở `DRAFT`, revision `0`. Bảng chuyển trạng thái đầy đủ:

  | Trạng thái hiện tại | Trạng thái tiếp theo hợp lệ |
  | --- | --- |
  | `DRAFT` | `PLANNED`, `CANCELLED` |
  | `PLANNED` | `IN_PROGRESS`, `CANCELLED` |
  | `IN_PROGRESS` | `COMPLETED`, `CANCELLED` |
  | `COMPLETED` | Không có |
  | `CANCELLED` | Không có |

  Chuyển trạng thái không có trong bảng, kể cả tự chuyển, bị từ chối. `COMPLETED` và `CANCELLED` là terminal.
- Có thể sửa tiêu đề và itinerary khi `DRAFT`, `PLANNED` hoặc `IN_PROGRESS`. Chỉ cho đổi ngày/xóa trip khi `DRAFT` hoặc `PLANNED`. Terminal state không cho ghi metadata, status, ngày hoặc itinerary; vẫn cho đọc. Request bị từ chối không tăng revision.
- Mọi cập nhật trip hiện có, gồm status, metadata, ngày, thêm/sửa/xóa item, đổi thứ tự/chuyển ngày và xóa trip, đều cung cấp revision client đã đọc. JSON command dùng `expectedRevision`; DELETE dùng strong `If-Match` mã hóa cùng revision để không cần body. API adapter chuẩn hóa cả hai thành một giá trị command. Response đọc/ghi thành công trả revision hiện tại. BE-303/304 chốt wire schema cụ thể trong OpenAPI.
- Application service mở một DB transaction, khóa ghi hàng trip có owner scope, so sánh `expectedRevision`, kiểm tra lifecycle và ID/owner của day, item, place liên quan, rồi thực hiện toàn bộ thay đổi và tăng revision đúng một lần. Revision cũ trả 409. Input sai hoặc không có quyền không thay đổi dữ liệu/revision. Không gọi provider ngoài trong transaction.
- Reorder/move phải tránh va chạm tạm thời với unique `(trip_day_id, position)` bằng position tạm hoặc deferred constraint chọn lúc migration. Đổi ngày từ chối loại bỏ day còn item; tạo/xóa day mới/rỗng trong cùng transaction. Timezone trip là IANA zone, dùng để hiểu ngày/giờ itinerary local.

## Phương án đã cân nhắc

- Version riêng từng item không bảo vệ một thao tác sắp thứ tự qua nhiều item/day.
- Last-write-wins làm mất chỉnh sửa đồng thời mà client không thấy conflict.
- Full State Pattern thêm class trước khi transition có hành vi đủ phức tạp; enum và bảng transition là đủ lúc đầu.

## Hệ quả và kiểm chứng

BE-035 test mọi transition hợp lệ/bị cấm. BE-303 đến BE-305 test revision cũ, race ở transaction độc lập, owner, move sai, rollback đổi ngày và ghi vào terminal state. BE-003 định nghĩa Problem Details cho 409. ADR này chốt giao thức; chưa có trip API hoặc schema.
