---
name: database-design
description: Thiết kế hoặc thay đổi schema PostgreSQL/PostGIS, migration Flyway, ràng buộc và truy vấn của Java backend.
---

# Thiết kế cơ sở dữ liệu

Bắt đầu từ bảng domain trong `docs/BE_JAVA_MASTER_PLAN.md`. Xác định khóa chính/ngoại, owner filter, tính duy nhất, index và hành vi xóa/archive cùng validation ở application. Flyway là nguồn schema; kiểm tra Hibernate mapping với `ddl-auto=validate`. Tìm kiếm bán kính dùng geography(Point,4326), kiểm tra tọa độ, GiST và `ST_DWithin` theo mét. Khi đổi thứ tự itinerary, xử lý unique `(day, position)` trong thao tác nguyên tử. Test migration và truy vấn không tầm thường trên PostgreSQL/PostGIS, gồm rollback và cách ly owner khi phù hợp. Không kết luận hành vi PostgreSQL chỉ từ test H2.
