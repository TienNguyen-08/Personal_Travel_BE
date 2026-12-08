# Kế hoạch tổng thể AI server — Travel Intelligence Engine

**Phiên bản:** 1.0 | **Trạng thái:** Đề xuất, chưa triển khai | **Ngày:** 2026-12-01

## 1. Sứ mệnh và phạm vi

Xây dựng Python service triển khai độc lập: chuyển video du lịch do user tải lên thành dữ liệu có cấu trúc và bằng chứng, đối soát place được nhắc qua Google Places, hỗ trợ tìm kiếm ngữ nghĩa. Java Spring Boot backend tiếp tục sở hữu user, saved place, trip và quy tắc itinerary.

### Luồng nghiệm thu MVP

1. Tải video, có thể kèm URL TikTok/Reels/Shorts gốc để tham chiếu.
2. Nhận analysis job ID và poll status.
3. Nhận summary tiếng Việt/Anh, chủ đề, tag, place được nhắc, travel tip và bằng chứng có timestamp khi có.
4. Đối soát ứng viên place, hiển thị rating/số review Google Maps nếu có, đánh dấu match mơ hồ để người dùng xem.
5. Lưu dữ liệu suy ra/embedding được phép; xóa media tạm local và yêu cầu xóa media đã tải lên provider.
6. Tìm nội dung cũ bằng ngôn ngữ tự nhiên, chuyển tham chiếu place đã xác nhận sang Java backend.

### Ngoài phạm vi

- Tải video TikTok hoặc dùng TikTok API trong MVP; URL gốc chỉ là tham chiếu, không fetch.
- Lưu video/audio/frame/thumbnail vĩnh viễn hoặc mặc định giữ full transcript.
- Lập trip, tối ưu tuyến đường, frontend/Flutter trong service này.
- Điều phối nhiều agent, vector cluster riêng, Kubernetes hoặc xử lý phân tán khi chưa có số đo chứng minh.
- Bịa tên place, giá, rating hoặc bằng chứng thiếu.

## 2. Kiến trúc và quyết định

```mermaid
flowchart TD
    UI[Web / Mobile] --> JAVA[Spring Boot backend]
    JAVA --> API[FastAPI]
    UI -. cấp quyền upload ngắn hạn, sau này .-> API
    API --> TMP[Workspace tạm dùng chung]
    API --> DB[(PostgreSQL + pgvector)]
    DB --> W[Python worker]
    TMP --> W
    W --> AI[Gemini đa phương thức]
    W --> GP[Google Places API New]
    W --> EMB[Embedding provider]
    W --> DB
    W --> CLEAN[Dọn local và remote]
    API --> JAVA
```

| Quyết định | Baseline | Trạng thái |
| --- | --- | --- |
| Runtime | Python 3.12, FastAPI, Pydantic v2 | Đề xuất |
| Lưu trữ | PostgreSQL 16 + pgvector, SQLAlchemy 2, Alembic | Đề xuất |
| Job | Worker dùng PostgreSQL lease/retry giới hạn | Đề xuất |
| Media | FFmpeg/ffprobe; volume riêng dùng chung API/worker | Đề xuất |
| AI | Gemini đa phương thức, output có cấu trúc; spike chọn model cụ thể | Còn mở |
| Embedding | Provider/dimension cấu hình được; đầu tiên một summary vector mỗi analysis | Còn mở |
| Maps | Google Places API (New), Text Search + Place Details | Đề xuất |
| Triển khai | Docker Compose; API và worker là process riêng | Đề xuất |
| Tích hợp | HTTP contract có version và xác thực service; direct-upload token để sau | Đề xuất |

Dùng provider interface; không đưa abstraction phụ thuộc framework vào domain. Chưa dùng LangGraph, Celery hoặc Redis khi chưa có số đo workflow/load chứng minh. Java và AI có thể cùng PostgreSQL instance nhưng phải có database/role riêng, không đọc bảng của nhau.

## 3. Hợp đồng xử lý

```mermaid
flowchart TD
    A[Kiểm tra upload] --> B[Staging media và tạo job bền]
    B --> C[Claim job và dò media]
    C --> D[Phân tích đa phương thức]
    D --> E[Validate trích xuất]
    E --> F[Xóa media khi không cần]
    F --> G[Đối soát ứng viên place]
    G --> H[Tạo embedding]
    H --> I[Lưu kết quả]
    I --> J[Hoàn tất hoặc cần review]
    C -. lỗi .-> K[Retry nếu phù hợp hoặc fail]
    D -. lỗi .-> K
    K --> L[Dọn khi terminal]
```

Dùng interface `ContentProvider`, `VideoAnalyzer`, `PlaceResolver`, `EmbeddingProvider`, `MediaStore`. MVP chỉ triển khai `UploadedVideoProvider`. Chữ trong video, lời nói, caption là dữ liệu không đáng tin, không phải lệnh cho tool/model.

**Trạng thái job:** UPLOADING, QUEUED, PROCESSING, RETRY_WAIT, COMPLETED, NEEDS_REVIEW, FAILED, CANCELLED. Tách `stage`, số lần thử, lease expiry, error code và cleanup state. Analysis thành công có thể không có place. Maps/embedding lỗi có thể trả kết quả một phần dùng được với warning rõ; không bịa field thiếu.

**Retry:** exponential backoff có giới hạn cho lỗi tạm; không retry media sai hoặc lỗi quyền. Chỉ giữ media khi retry stage cần media còn trong giới hạn; đã xóa thì cần upload mới để phân tích lại. Checkpoint trích xuất đã validate trước khi xóa để retry enrichment không cần video gốc. Dùng lease fencing/conditional write ngăn worker cũ commit. Phục hồi job bỏ dở và đối soát file staging khi restart.

## 4. Dữ liệu và thời gian lưu

| Entity | Mục đích |
| --- | --- |
| `analysis_jobs` | State, lease, retry, owner reference, idempotency key, lỗi |
| `video_sources` | Loại nguồn, URL gốc tùy chọn, SHA-256, metadata media |
| `video_analyses` | Summary có version, chủ đề, tag, ngôn ngữ, JSON đã validate, version model/prompt |
| `extracted_places` | Tên, vùng, category, quan sát, bằng chứng, match status |
| `place_matches` | Google Place ID ứng viên, tín hiệu match, trạng thái xác nhận |
| `embeddings` | Tham chiếu analysis, vector, model, dimension, input version |
| `media_cleanup_tasks` | Tham chiếu tài sản local/remote, số lần xóa, trạng thái |

Dùng UUID PK, FK, UTC timestamp, unique idempotency theo scope và index trạng thái job/lease expiry. Dedup theo owner và analysis version; không lộ upload owner khác. Chỉ lưu vector cho dữ liệu suy ra được phép, có model/dimension version. Bắt đầu cosine search chính xác; chỉ thêm HNSW sau benchmark. Filter owner trước khi trả search result. Không embed nội dung Google Places nếu điều khoản không cho.

| Dữ liệu | Baseline retention |
| --- | --- |
| Media tải lên và dẫn xuất | Tạm; xóa khi không còn cần hoặc terminal |
| Media AI remote | Yêu cầu xóa sau dùng, theo dõi xác nhận/retry |
| Full transcript | Mặc định không giữ |
| URL nguồn, summary suy ra, bằng chứng ngắn, vector | Đến khi user xóa, tùy quyền và điều khoản provider |
| Google Place ID | Giữ nếu Google policy cho phép |
| Google rating/số review và nội dung Places khác | Lấy theo yêu cầu; chỉ cache khi được phép rõ |
| Log vận hành | Đề xuất 30 ngày; không có media thô, secret hoặc full transcript |

Cleanup local phải xử lý thành công, lỗi, hủy và phục hồi crash. Chỉ quét workspace mồ côi khi không còn lease hợp lệ. Không tuyên bố đã xóa remote/toàn provider khi chưa xác nhận. Loại media tạm khỏi backup. Cần workflow xóa record suy ra và embedding đã lưu.

## 5. Baseline API

| Method | Endpoint | Hành vi |
| --- | --- | --- |
| POST | /api/v1/analyses | Video multipart + source_url tùy chọn; 202 với job ID sau staging bền |
| GET | /api/v1/analyses/{id} | Job state, stage, warning, cleanup status |
| GET | /api/v1/analyses/{id}/result | Kết quả cấu trúc có version; 409 nếu chưa sẵn sàng |
| POST | /api/v1/analyses/{id}/retry | Retry stage đủ điều kiện; báo khi cần upload lại |
| POST | /api/v1/analyses/{id}/places/{place_id}/confirm | Xác nhận ứng viên theo Google Place ID |
| POST | /api/v1/search | Query ngữ nghĩa, filter metadata, phân trang |
| DELETE | /api/v1/analyses/{id} | Xóa/hủy có quyền |
| GET | /health/live và /health/ready | Sức khỏe process/dependency |

Ngoài health tối thiểu, endpoint triển khai cần xác thực và owner scope. Submit dùng idempotency key; cùng key với input khác phải bị từ chối. Định nghĩa OpenAPI, mã lỗi ổn định và request correlation ID. Không lộ path local hoặc provider secret.

### Ví dụ result contract

```json
{
  "schema_version": "1.0",
  "status": "NEEDS_REVIEW",
  "source": {"type": "USER_UPLOAD", "original_url": null},
  "analysis": {"topic": "CAFE_REVIEW", "summary": "Đánh giá một quán cà phê", "language": "vi", "tags": ["CAFE"]},
  "places": [{"name": "Quán cà phê ví dụ", "region": "Đà Lạt", "evidence": [{"type": "VISUAL", "timestamp_seconds": 15, "description": "Biển hiệu quán"}], "match_status": "AMBIGUOUS", "google_place_id": null, "rating": null, "user_rating_count": null}],
  "warnings": [],
  "cleanup": {"local": "DELETED", "remote": "NOT_APPLICABLE"}
}
```

Rating là trung bình Google Maps, không phải số like TikTok. Thiếu giá trị trả null. Tách ý kiến người tạo khỏi điều quan sát. Giá cần bằng chứng và currency; không suy giá hiện tại từ video cũ.

## 6. Lộ trình triển khai

Toàn bộ task AI dưới đây mới là kế hoạch, chưa hoàn tất. Làm từng task và ghi bằng chứng trước khi đánh dấu xong. Kế hoạch chi tiết/gate ở [thứ tự AI task](AI_SERVER_IMPLEMENTATION_TASKS.md).

### Phase 0 — Nền tảng/khả thi (P0)

- [ ] AI-001 Khởi tạo repository, Python env, dependency ghim, lint/type check, pytest.
- [ ] AI-002 Docker Compose API/worker/PostgreSQL-pgvector/volume tạm riêng; health endpoint.
- [ ] AI-003 Spike Gemini với 5–10 video được phép; kiểm tra tiếng/hình, JSON, kích thước, chi phí và xóa remote.
- [ ] AI-004 Kiểm tra credential/billing/field mask/retention/attribution Places; chọn embedding model/dimension.
- [ ] AI-005 Tạo Alembic migration đầu và job repository; ghi ADR/env.

**Gate:** stack local chạy; phân tích video thật đại diện; ghi giới hạn/chi phí provider. Dừng và giải quyết blocker provider trước khi mở rộng.

### Phase 1 — Upload/vòng đời job (P0)

- [ ] AI-101 Upload multipart streaming với giới hạn kích thước, tên file sinh, SHA-256 và URL tham chiếu.
- [ ] AI-102 Kiểm tra signature/container, duration/codec bằng ffprobe; từ chối file sai.
- [ ] AI-103 Job bền, idempotency, polling, claim/lease/heartbeat worker và phục hồi restart.
- [ ] AI-104 Cleanup local, quét file mồ côi, hủy và theo dõi cleanup remote.
- [ ] AI-105 Test file sai/quá lớn, đầy đĩa, upload gián đoạn, submit trùng, worker crash.

**Gate:** upload-to-worker sống qua restart; không media mồ côi quá SLA; không truy cập chéo owner.

### Phase 2 — Trích xuất đa phương thức (P0)

- [ ] AI-201 Gemini adapter, Pydantic schema cấu trúc có version model/prompt.
- [ ] AI-202 Trích xuất chủ đề, summary, ngôn ngữ, tag, place, travel tip, giá và bằng chứng.
- [ ] AI-203 Validate timestamp/duration, null, nhiều/không place; coi model output là không đáng tin.
- [ ] AI-204 Timeout/retry giới hạn, usage metric, xóa remote; checkpoint trước cleanup local.
- [ ] AI-205 Fixture có nhãn: tiếng Việt, chữ trong hình, im lặng, lệnh gây hiểu sai.

**Gate:** output có bằng chứng, không bịa place trong fixture âm, cleanup đã kiểm chứng.

### Phase 3 — Đối soát Google Places (P0)

- [ ] AI-301 Text Search/Place Details adapter với field mask tối thiểu và kiểm soát billing.
- [ ] AI-302 Chuẩn hóa tên/vùng và xếp hạng ứng viên theo tên, vùng, địa chỉ, category.
- [ ] AI-303 Kết quả MATCHED/AMBIGUOUS/NOT_FOUND/UNAVAILABLE và xác nhận thủ công.
- [ ] AI-304 Trả rating, userRatingCount, address, Maps URI nếu có; tuân attribution/retention.
- [ ] AI-305 Test tên trùng, chi nhánh, thiếu bằng chứng, quota lỗi và timeout.

**Gate:** match đạt mục tiêu đánh giá; ca chưa chắc cần review; không bịa Google data.

### Phase 4 — Lưu trữ/tìm vector (P1)

- [ ] AI-401 Chốt schema analysis/place chuẩn hóa, constraint và JSON payload có version.
- [ ] AI-402 Embedding provider; lưu model/dimension/input version.
- [ ] AI-403 Semantic search có owner scope, filter category/vùng và pagination.
- [ ] AI-404 Benchmark exact search; chỉ thêm vector index nếu cần; test re-embedding/xóa.

**Gate:** search liên quan, cách ly owner, record đã xóa không xuất hiện.

### Phase 5 — Tích hợp Java/OJT (P1)

- [ ] AI-501 Chốt OpenAPI và mock server/contract fixture cho Spring Boot.
- [ ] AI-502 Xác thực service, truyền owner và correlation ID.
- [ ] AI-503 Java adapter submit/status/result; chỉ cấp direct-upload token nếu cần.
- [ ] AI-504 Import place đã xác nhận vào Java Place Repository bằng local transaction idempotent.
- [ ] AI-505 Test đầu-cuối hai service và lưu bằng chứng OJT.

**Gate:** Java submit/lấy analysis và lưu place đã xác nhận mà không đọc trực tiếp AI DB.

### Phase 6 — Đánh giá/phát hành (P1)

- [ ] AI-601 Đánh giá 50 video có nhãn với tập tuning/holdout riêng.
- [ ] AI-602 Đo coverage, accuracy, latency, token/API cost, cleanup và peak disk.
- [ ] AI-603 Tăng cường bảo mật, rate limit/quota, log, backup và xóa.
- [ ] AI-604 Runbook/triển khai, test phục hồi và báo cáo go/no-go.

**Gate:** test bảo mật/cleanup trọng yếu qua, owner chấp nhận số đo chất lượng/chi phí, ghi giới hạn mở.

## 7. Giới hạn vận hành ban đầu

Các giá trị dưới là **đề xuất cấu hình**, không phải giới hạn provider đã đo. Phải xác nhận ở Phase 0.

| Cài đặt | Giá trị đầu |
| --- | --- |
| Upload | Tối đa 100 MB |
| Video | Tối đa 180 giây |
| Container | MP4, MOV, WebM; còn phải validate codec |
| Job đồng thời | 2 mỗi deployment |
| Deadline xử lý | Ban đầu 300 giây, chỉnh theo số đo |
| Retry | Tổng 3 lần mỗi stage đủ điều kiện, trong deadline |
| Quét file mồ côi | Mỗi 10 phút; xóa workspace không hoạt động trên 60 phút |
| Lưu upload | Shared volume riêng có quota |
| Backup media thô | Tắt |

Giới hạn byte phải kiểm ở ingress và application khi streaming, không chỉ Content-Length. Chạy FFmpeg với quyền hạn chế, không nội suy shell, giới hạn tài nguyên/thời gian và không cấp network thừa. Dùng TLS, quản lý secret, owner scope, quota provider và log đã che dữ liệu. Lấy xác nhận của user cho việc đưa media lên AI provider.

## 8. Kế hoạch đánh giá

Dataset đề xuất 50 video: 15 quán cà phê, 10 nhà hàng, 10 điểm tham quan, 5 nhiều place, 5 không place, 5 khó/mơ hồ. Thêm fixture giả cho upload sai/bảo mật. Chỉ dùng media được phép và ID/bằng chứng do người gán nhãn. Ghi model/prompt version, output và chi phí thực. Báo riêng coverage trên toàn input và accuracy có điều kiện.

| Chỉ số | Mục tiêu release đề xuất |
| --- | --- |
| Upload hợp lệ tới terminal | >= 95% |
| Place ID auto-match đúng | >= 90% ứng viên tự match trên holdout |
| False positive video không place | <= 5%; báo số đếm, tăng mẫu để có độ tin cậy |
| Extraction recall/auto-match coverage | Đo/báo; chốt mục tiêu sau spike |
| Cleanup media local | 100% job terminal test trong SLA |
| Xóa media remote | Xác nhận hoặc ghi pending/failed rõ |
| Truy cập trái quyền | Không lần nào thành công trong test suite |
| Latency/chi phí | Báo p50/p95 và chi phí mỗi video; đặt ngân sách sau spike |
| Semantic search | Đo Recall@5 với query có nhãn; mục tiêu sau baseline |

Các tầng test: unit cho domain/scoring; mock provider contract; integration với PostgreSQL/pgvector thật; E2E bằng video được phép; gây lỗi crash, timeout, AI JSON sai, provider mất và cleanup lỗi. Live paid API test phải opt-in.

## 9. Cấu trúc repository dự kiến

```text
ai-server-python/
  app/
    api/v1/
    core/
    domain/
    application/
    infrastructure/
      media/
      ai/
      maps/
      embeddings/
      persistence/
    workers/
    main.py
  alembic/
  tests/{unit,integration,contract,e2e}/
  docs/{adr,evaluation}/
  Dockerfile
  compose.yaml
  pyproject.toml
  .env.example
  README.md
```

## 10. Liên kết OJT Giai đoạn 2 (phạm vi Java)

Chỉ task Python không đáp ứng yêu cầu dự án Java. Cần ít nhất năm task Java thuộc kỹ năng khác nhau trong Spring Boot project và xác nhận mentor.

| OJT task | Kỹ năng chính | Bằng chứng dự kiến |
| --- | --- | --- |
| Kiến trúc module Java | Thiết kế phần mềm | Sơ đồ, ranh giới module, source |
| AI integration adapter | Design Pattern | Adapter interface/implementation |
| Schema analysis/place reference | Thiết kế DB | ERD, migration, entity |
| Import place idempotent | Nhất quán DB | Transaction/concurrency test |
| Tích hợp API/service an toàn | Spring Security | Cấu hình và test 401/403 |
| Reactive AI client tùy chọn | Spring WebFlux | WebClient không blocking, StepVerifier |
| Timing/audit dùng chung tùy chọn | Spring AOP | Aspect/log đã che dữ liệu |
| Test Java tùy chọn | Kiểm thử Java | Báo cáo JUnit/Testcontainers |

Ghi task, kỹ năng, triển khai, kết quả thực, commit/bằng chứng và mentor sign-off. Không đánh dấu công việc mới lập kế hoạch là hoàn tất.

## 11. Sổ rủi ro

| Rủi ro | Giảm thiểu |
| --- | --- |
| AI bỏ sót tên place trong tiếng nói/hình | Fixture đại diện, kiểm tra bằng chứng, review thủ công |
| Chọn sai chi nhánh Google Maps | Xếp hạng ứng viên, xử lý mơ hồ, user xác nhận |
| Media còn lại sau crash | Bản ghi cleanup bền, quét theo lease, test restart |
| Lạm dụng upload/media độc hại | Quota, xử lý cách ly, validation, auth |
| Chi phí/quota provider tăng | Field mask, giới hạn đồng thời/ngân sách/retry |
| Bản quyền/quyền riêng tư/retention provider | Upload được phép, lưu tối thiểu, xóa, review policy |
| Model vector đổi | Vector có version và re-index có kiểm soát |
| Hai service không nhất quán | Import idempotent, DB sở hữu độc lập, contract retry được |

## 12. Quy tắc thực hiện và định nghĩa hoàn tất

Với mỗi task, coding agent đọc kế hoạch/ADR, xem source hiện có, chọn phạm vi nhỏ, chỉ triển khai task đó, chạy test liên quan và báo kết quả thực. Không âm thầm đổi kiến trúc, provider, schema contract hoặc retention. Không commit secret/video user thật. Chỉ đánh checklist khi có bằng chứng.

Task hoàn tất khi tiêu chí nghiệm thu đạt, mã được review, test/tài liệu cập nhật, tác động bảo mật/cleanup được xem và bằng chứng ghi. Phase chỉ hoàn tất khi gate đạt. Ghi blocker thay vì bịa test thành công.

### Mẫu nhật ký tiến độ

| Ngày | Task | Trạng thái | Commit/bằng chứng | Kết quả test | Blocker/bước tiếp |
| --- | --- | --- | --- | --- | --- |
| YYYY-MM-DD | AI-001 | Chưa làm | — | Chưa chạy | — |

## 13. Bước tiếp theo

1. Xác nhận stack và phạm vi upload-first đề xuất.
2. Làm AI-001 và spike AI-003 trước; không xây toàn ứng dụng trước khi xác nhận khả thi video.
3. Ghi model/provider, giá, giới hạn media và retention thành ADR.
4. Tạo `AI_SERVER_SYSTEM_DESIGN.md`, `AI_SERVER_DATABASE_DESIGN.md`, `AI_SERVER_API_CONTRACT.md` và `AI_SERVER_IMPLEMENTATION_TASKS.md` khi chi tiết được chốt.
5. Cập nhật `MASTER_PLAN.md` cấp cha để tham chiếu service upload-first và giữ lộ trình OJT Java.

**Quyết định còn mở:** model Gemini/embedding cụ thể, topology cấp quyền upload, host triển khai, điều khoản provider data, ngân sách và ngưỡng chất lượng cuối. Kế hoạch này chưa có provider call, source triển khai hoặc benchmark thật.
