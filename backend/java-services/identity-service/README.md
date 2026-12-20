# Identity Service
- **Ownership:** `accounts`, `refresh_token_sessions` (Database: `social_identity_dev`, user: `identity_app`).
- **Port:** `8081`
- **Swagger:** `http://localhost:8081/swagger-ui.html`
- **Health:** `http://localhost:8081/actuator/health`
- **Biến môi trường chính:** `IDENTITY_DB_HOST`, `IDENTITY_DB_PORT`, `IDENTITY_DB_NAME`, `IDENTITY_DB_USER`, `IDENTITY_DB_PASSWORD`, `JWT_ISSUER`, `JWT_SECRET`.
