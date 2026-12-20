# API Gateway
- **Ownership:** Không sở hữu dữ liệu nghiệp vụ; quản lý routing, xác thực JWT, CORS, `X-Request-Id` và Rate Limit trên Redis.
- **Port:** `8080`
- **Health:** `http://localhost:8080/actuator/health`
- **Biến môi trường chính:** `REDIS_HOST`, `REDIS_PORT`, `JWT_ISSUER`, `JWT_SECRET`, `IDENTITY_SERVICE_URL`, `USER_SERVICE_URL`.
