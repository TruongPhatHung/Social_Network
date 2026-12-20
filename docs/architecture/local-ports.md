# Bảng phân bổ Port môi trường Local

| Thành phần | Port | Ghi chú |
| :--- | :--- | :--- |
| API Gateway | 8080 | Điểm vào duy nhất cho Web, Admin, Mobile |
| Identity Service | 8081 | Tài khoản, JWT, Refresh Token Session |
| User Service | 8082 | Hồ sơ cá nhân, Privacy Settings, Onboarding |
| Social Service | 8083 | Kết bạn, Follow, Block (Giai đoạn 3) |
| Post Service | 8084 | Bài viết, Comment, Reaction (Giai đoạn 4) |
| Media Service | 8085 | Upload, Metadata, MinIO (Giai đoạn 4) |
| React Social Web | 5173 | Vite dev server |
| React Admin Web | 5174 | Vite dev server |
| PostgreSQL (Docker) | 5433 | Map từ 5432 trong container `sp-postgres` |
| Redis (Docker) | 6379 | Rate limit & cache (`sp-redis`) |
| Mailpit SMTP / UI | 1025 / 8025 | Giả lập gửi mail local (`sp-mailpit`) |
