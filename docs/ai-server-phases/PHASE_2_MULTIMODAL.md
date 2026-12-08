# Phase 2 — Trích xuất đa phương thức (P0)

**Mục tiêu:** Tạo kết quả trích xuất có version/bằng chứng đáng tin rồi giải phóng media. **Đầu vào:** gate Phase 1 và ADR Gemini. **Đầu ra:** fixture đại diện cho summary/place đã validate, fixture âm không bịa địa điểm, cleanup được kiểm chứng. Mọi mục vẫn chưa thực hiện.

## AI-201 — Analyzer adapter và schema

- **Phụ thuộc:** AI-003/103. **Đầu ra:** port `VideoAnalyzer`, Gemini adapter, Pydantic input/output schema có version và registry prompt/model.
- **Bước làm:** gắn version model/prompt vào job; yêu cầu provider trả cấu trúc; map lỗi transport/schema thành mã nội bộ ổn định; tách payload provider khỏi domain DTO; che log. Adapter phải thay được mà domain không phụ thuộc SDK.
- **Nghiệm thu:** JSON hợp lệ map xác định; thiếu/sai field fail validation; mọi kết quả ghi model, prompt và schema version. **Test:** mock provider contract, round trip schema.

## AI-202 — Hành vi trích xuất

- **Phụ thuộc:** AI-201. **Đầu ra:** chủ đề, summary ngắn, ngôn ngữ, tag, place được nhắc, mẹo du lịch, giá và bằng chứng có timestamp.
- **Bước làm:** định nghĩa taxonomy, cấu trúc bằng chứng ngắn và phân biệt quan sát với ý kiến người tạo; lấy dấu hiệu từ tiếng nói/hình/caption; giá phải có bằng chứng và currency; cho phép không có place và unknown = null; cảnh báo field không hỗ trợ.
- **Nghiệm thu:** ví dụ Việt/Anh cho summary đọc được; mỗi khẳng định place/tip/price dẫn tới bằng chứng có sẵn; không bịa rating/place. **Test:** clip dương và không có place đã gán nhãn.

## AI-203 — Validate output không đáng tin

- **Phụ thuộc:** AI-202/102. **Đầu ra:** validation/normalization trước khi lưu hoặc dùng tool.
- **Bước làm:** giới hạn độ dài text/list và enum, kiểm tra timestamp trong duration, chuẩn hóa rỗng thành null, khử nhắc place trùng mà giữ bằng chứng; bỏ qua lệnh chèn trong video hoặc output provider; không dùng model text làm lệnh tool/URL.
- **Nghiệm thu:** timestamp sai và lệnh độc hại bị từ chối hoặc giảm cấp kèm cảnh báo; nhiều place/không place vẫn hợp lệ. **Test:** JSON đối kháng, prompt injection, fixture biên.

## AI-204 — Timeout, checkpoint và xóa remote

- **Phụ thuộc:** AI-201–203/104. **Đầu ra:** retry theo deadline, usage metric, checkpoint đã validate bền và cleanup tích hợp.
- **Bước làm:** phân loại lỗi provider retry được, giới hạn số lần/deadline, ghi token/latency/ước chi phí; checkpoint trích xuất đã validate theo cách atomic trước khi xóa media local; đưa xóa remote vào hàng đợi và theo dõi xác nhận thật; tiếp tục Places/embedding từ checkpoint không cần video.
- **Nghiệm thu:** retry enrich không mở lại video; crash giữa checkpoint/cleanup phục hồi được; xóa remote được xác nhận hoặc hiển thị pending/failed. **Test:** timeout, JSON sai, crash point, xóa lỗi.

## AI-205 — Fixture đánh giá có nhãn

- **Phụ thuộc:** AI-202/203. **Đầu ra:** manifest fixture được phép và nhãn người đánh giá cho khẳng định/bằng chứng mong đợi.
- **Bước làm:** gồm tiếng Việt/Anh, biển hiệu trong hình, clip im lặng/nhiều place, tên mơ hồ, không place và lệnh gây hiểu sai; gán timestamp, tên, ngôn ngữ, độ không chắc; chỉ lưu media có quyền và ghi nguồn quyền.
- **Nghiệm thu:** fixture tái lập được mà không commit video user thật; script đánh giá báo bỏ sót/false positive từng ca. **Bằng chứng:** manifest, nhãn và baseline report.

## Gate của phase

So kết quả thật với nhãn; xem checkpoint và bản ghi cleanup local/remote. Ghi version model/prompt và lỗi đã biết trước khi tự động đối soát place.
