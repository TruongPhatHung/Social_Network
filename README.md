# Social Platform (Monorepo)

Nền tảng mạng xã hội kiến trúc microservices lai (Spring Boot cho nghiệp vụ cốt lõi, NestJS cho realtime từ giai đoạn 8). Mọi nội dung mạng xã hội đều yêu cầu đăng nhập; Guest chỉ truy cập các trang giới thiệu và xác thực.

## 1. Phiên bản công cụ đã chốt
- **JDK:** Java 21 LTS (`21.0.11`)
- **Spring Boot:** `3.4.1` (Spring Cloud `2024.0.0`)
- **Node.js:** `22.x`
- **Hạ tầng local (Docker):** PostgreSQL 16 (port `5433`), Redis 7 (port `6379`), Mailpit (`1025` / `8025`)

## 2. Thứ tự khởi động mỗi ngày
1. Mở **Docker Desktop** và chờ trạng thái `Engine running`.
2. Đảm bảo hạ tầng đang chạy:
   ```cmd
   docker compose --env-file .env -f infrastructure/compose/docker-compose.dev.yml up -d
   docker compose --env-file .env -f infrastructure/compose/docker-compose.dev.yml ps
   ```
3. Mở thư mục gốc trong **IntelliJ IDEA** và chạy các service theo thứ tự phụ thuộc:
   - `IdentityServiceApplication` (port `8081`)
   - `UserServiceApplication` (port `8082`)
   - `ApiGatewayApplication` (port `8080`)

## 3. Địa chỉ API theo client
- **React Web / Postman / Flutter Chrome:** `http://localhost:8080`
- **Android Emulator:** `http://10.0.2.2:8080`
- **Điện thoại thật cùng Wi-Fi:** `http://<IP-LAN-may-dev>:8080`

## 4. Điểm kiểm tra nhanh (Health & Swagger)
- Gateway Health: `http://localhost:8080/actuator/health`
- Identity Swagger: `http://localhost:8081/swagger-ui.html`
- User Swagger: `http://localhost:8082/swagger-ui.html`
- Mailpit Inbox: `http://localhost:8025`

## 5. Quy tắc dừng & reset dữ liệu an toàn
- Dừng ứng dụng trong IntelliJ trước khi tắt Docker.
- Dừng container nhưng **giữ nguyên dữ liệu**: `docker compose -f infrastructure/compose/docker-compose.dev.yml stop`
- Chỉ dùng `down -v` khi chủ động muốn xóa sạch toàn bộ dữ liệu local để khởi tạo lại từ đầu.
- Xem bảng port đầy đủ tại `docs/architecture/local-ports.md`.
