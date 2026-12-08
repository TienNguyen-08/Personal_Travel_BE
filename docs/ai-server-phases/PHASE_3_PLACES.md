# Phase 3 — Đối soát Google Places (P0)

**Mục tiêu:** Xác định địa điểm thận trọng và cho user xác nhận khi chưa chắc. **Đầu vào:** gate Phase 2 và ADR policy Places. **Đầu ra:** đo chất lượng match, ứng viên mơ hồ cần review, không bịa field Google. Mọi mục vẫn chưa thực hiện.

## AI-301 — Places API adapter

- **Phụ thuộc:** AI-004/202. **Đầu ra:** `PlaceResolver` adapter cho Text Search và Place Details (New).
- **Bước làm:** cấu hình deadline, ngân sách quota và field mask tối thiểu; xử lý non-2xx, throttling, lỗi tạm; ghi bộ đếm usage/chi phí mà không lưu secret/response field thừa; theo ADR attribution/retention.
- **Nghiệm thu:** mock adapter map thành công/lỗi; live test opt-in lấy field cần với billing ghi rõ. **Test:** contract fixture, quota, timeout.

## AI-302 — Tạo và xếp hạng ứng viên

- **Phụ thuộc:** AI-301/203. **Đầu ra:** chuẩn hóa tên/vùng xác định được và điểm ứng viên có thể giải thích.
- **Bước làm:** dựng query từ tên/vùng có bằng chứng; so tên chuẩn, vùng, địa chỉ, category; giữ thành phần điểm và top candidates; không auto-match khi thiếu vùng hoặc chuỗi có nhiều chi nhánh hợp lý, trừ khi vượt ngưỡng rõ.
- **Nghiệm thu:** chạy lại có cùng thứ hạng; ca chi nhánh/tên trùng lộ độ không chắc; version ngưỡng và test set. **Test:** fixture tính điểm và ví dụ có nhãn.

## AI-303 — Kết quả và xác nhận

- **Phụ thuộc:** AI-302/103. **Đầu ra:** trạng thái MATCHED, AMBIGUOUS, NOT_FOUND, UNAVAILABLE và endpoint xác nhận theo owner.
- **Bước làm:** đặt ngưỡng và khoảng cách điểm; provider lỗi là UNAVAILABLE chứ không phải NOT_FOUND; lưu Google Place ID ứng viên/tín hiệu match; chỉ xác nhận ứng viên thuộc analysis/place đó, trong transaction và idempotent; cập nhật job thành COMPLETED/NEEDS_REVIEW phù hợp.
- **Nghiệm thu:** ca chưa chắc không tự xác nhận; xác nhận trùng an toàn; owner khác không truy cập; kết quả không place vẫn hoàn tất được. **Test:** biên ngưỡng, auth, concurrency.

## AI-304 — Field hiển thị và policy

- **Phụ thuộc:** AI-301/303. **Đầu ra:** rating, userRatingCount, address, Maps URI tùy chọn trong result contract.
- **Bước làm:** chỉ lấy Details cho ứng viên cần; field thiếu là null; phân biệt rating trung bình Google với tương tác video; thêm attribution bắt buộc; chỉ fetch/cache/store theo ADR policy, có hết hạn hoặc lấy theo yêu cầu.
- **Nghiệm thu:** response ghi đúng nguồn và unknown = null; không có field cache cũ vi phạm policy. **Test:** mapping field thiếu và review policy.

## AI-305 — Đánh giá đối soát

- **Phụ thuộc:** AI-302–304. **Đầu ra:** regression suite có nhãn và báo cáo chất lượng.
- **Bước làm:** bao phủ tên trùng, nhiều chi nhánh, bằng chứng hình/tiếng nói mâu thuẫn, nhiều place, thiếu vùng, không ứng viên, quota lỗi, timeout; đo precision/coverage auto-match riêng; xem từng false match.
- **Nghiệm thu:** không bịa Google ID/data; ngưỡng đạt mục tiêu trên holdout hoặc vẫn là blocker; mọi mơ hồ có thể review. **Bằng chứng:** số đếm gốc, confusion matrix, version ngưỡng.

## Gate của phase

Cần người review lỗi ứng viên và tuân thủ Google policy. Không tinh chỉnh ngưỡng trên holdout set.
