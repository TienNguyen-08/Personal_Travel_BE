# ADR 0001: Baseline khởi tạo Java backend

Trạng thái: Đã chấp nhận cho BE-001 (2026-12-02)

## Bối cảnh

Backend độc lập cần build bằng Java 21, Spring Boot 3.x và Gradle Wrapper được lưu trong repository. Lúc khởi tạo chưa có schema DB hoặc endpoint người dùng; các BE task sau sẽ bổ sung.

## Quyết định

- Dùng Java 21 cho Gradle toolchain và runtime.
- Cố định Spring Boot 3.5.16 và Gradle Wrapper 8.14.6. Spring Boot 3.5 hỗ trợ Gradle từ 8.4; Gradle 8.14.6 hỗ trợ Java 21 và có các bản sửa mới nhất của nhánh 8.14 tại thời điểm bắt đầu.
- Dùng starter Spring MVC và Actuator health. Dùng BOM do Spring Boot quản lý phiên bản dependency.
- Tổ chức `com.travelplanner` thành `auth`, `place`, `trip`, `shared`. Mỗi module sẽ sở hữu entity/repository khi được triển khai; liên module gọi qua application interface.
- Khi BE-102 triển khai xác thực, dùng session phía server, cookie Secure HttpOnly, CSRF và CORS giới hạn. Không có tài khoản/mật khẩu mặc định. Quyết định token cho mobile để sau.
- Hoãn PostgreSQL/PostGIS, Flyway và Hibernate validation sang BE-002. Context test BE-001 không cần DB.

## Kiểm chứng

Chạy `bash scripts/quality_gate.sh` từ root và `./gradlew clean check` từ `backend-java/` với JDK 21. Context test phải khởi động Spring Boot.

## Nguồn tham khảo

- [Yêu cầu hệ thống Spring Boot 3.5](https://docs.spring.io/spring-boot/3.5/system-requirements.html)
- [Yêu cầu Gradle plugin Spring Boot](https://docs.spring.io/spring-boot/3.5/gradle-plugin/)
- [Ghi chú phát hành Gradle 8.14.6](https://docs.gradle.org/8.14.6/release-notes.html)
- [Ma trận tương thích Java của Gradle](https://docs.gradle.org/current/userguide/compatibility.html)
