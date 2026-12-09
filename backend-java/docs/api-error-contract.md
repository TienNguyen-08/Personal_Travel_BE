# Hợp đồng lỗi HTTP — BE-003

API trả lỗi bằng `application/problem+json` theo RFC 9457. Body có `type`, `title`, `status`, `detail`, `instance` và hai extension ổn định: `code`, `requestId`. `type` hiện là `about:blank`; client dùng HTTP status và `code` để xử lý. Lỗi Bean Validation có thêm `violations` gồm `field` và `message`, sắp xếp theo field/message. Body không chứa giá trị input bị từ chối, stack trace hoặc thông báo parser.

Ví dụ body không hợp lệ:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Request validation failed.",
  "instance": "/api/v1/places",
  "code": "VALIDATION_FAILED",
  "requestId": "a5d19861-4928-4d39-af1e-9a536c5390db",
  "violations": [{"field": "name", "message": "must not be blank"}]
}
```

Header `X-Request-ID` được phản hồi ở mọi request. Client có thể gửi ID gồm 1–64 ký tự ASCII chữ, số, `.`, `_` hoặc `-`; giá trị khác được thay bằng UUID mới. ID có trong MDC trong thời gian xử lý request và được xóa sau đó.

| HTTP | `code` hiện dùng | Ý nghĩa |
| --- | --- | --- |
| 400 | `VALIDATION_FAILED`, `BAD_REQUEST` | DTO/query validation hoặc request không đọc được |
| 401 | `UNAUTHENTICATED`, `INVALID_CREDENTIALS` | Thiếu session hoặc login không hợp lệ; không tiết lộ login có tồn tại hay không |
| 403 | `FORBIDDEN` | CSRF token thiếu/sai hoặc thao tác bị quy tắc toàn cục từ chối |
| 404 | `NOT_FOUND` | Route/tài nguyên không tồn tại; tài nguyên owner khác cũng phải trả cùng dạng này khi BE-103 triển khai |
| 405 | `METHOD_NOT_ALLOWED` | Method sai; giữ header `Allow` |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | Media type sai |
| 409 | `REVISION_CONFLICT` | Ví dụ cho `ApiException` trong contract test; BE-303/304 sẽ dùng khi triển khai revision thật |
| 500 | `INTERNAL_ERROR` | Chi tiết server được che |

OpenAPI runtime ở `/v3/api-docs`. `components.schemas.ApiProblem` và các `components.responses` cho 400, 401, 403, 404, 409, 500 là mẫu dùng lại. BE-102 đã nối 401/403 vào Spring Security và auth route; xem [hợp đồng session](auth-api.md). Các feature sau chọn mã lỗi domain ổn định qua `ApiException`, không đưa trạng thái owner khác vào body.
