# 🛡️ Devify — Drop-in Authentication Starter for Spring Boot

Devify is a modular, secure, and production-ready authentication starter library for **Spring Boot 3.4.x** and **Spring Security 6.x**. It provides everything small, medium, or enterprise Spring Boot projects need for auth in minutes:
- **Direct Auth**: Email/password registration, login, email verification (link & OTP), password reset.
- **JWT & Session Management**: Stateless access tokens with sliding refresh token rotation, device metadata tracking (IP, User-Agent, Device Type), and multi-device session revocation.
- **Social OAuth2**: Built-in Google & GitHub OAuth2 with transient cookie handoff.
- **In-Memory Rate Limiting**: Sliding-window token bucket filter returning `X-RateLimit-*` headers and HTTP 429 on abuse.
- **Automated Database Cleanup**: Daily `@Scheduled` cron purging expired sessions and tokens via indexed queries.
- **Out-of-the-box CORS**: Preconfigured for modern SPA frontends (Vite, React, Next.js, Vue on ports 5173, 3000, 8080, etc.).
- **User Profile API**: First-class `GET /auth/me` and `POST /auth/change-password` endpoints.
- **Distributed Observability**: W3C OpenTelemetry `traceparent` propagation and structured `logfmt` audit logging.
- **Zero Boilerplate**: Drop in the dependency, set environment variables, and start coding business logic.

---

## 📦 Maven Starter Dependency

Add the starter dependency to your consumer Spring Boot application's `pom.xml`:

```xml
<dependency>
    <groupId>io.github.hemantsikarwar2212</groupId>
    <artifactId>devify-auth-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

> **Note**: To publish the starter locally to your Maven cache (`~/.m2`), run `mvn clean install` inside `main/backend/devify-auth-starter`.

---

## 📂 Workspace Structure

```
devify/
 ├── docs/                          # Architecture & in-depth guides
 │    ├── beginners_guide.md        # 🔰 Concepts explained with analogies
 │    ├── hld.md                    # 📐 High-Level architecture and flows
 │    ├── lld.md                    # 📐 Class package diagrams and database schemas
 │    └── how_to_use.md             # 🚀 Setup, developer credentials, and API specifications
 ├── main/
 │    └── backend/
 │         ├── devify-auth-starter/ # 📦 Reusable Spring Boot Auto-Configuration Starter
 │         └── devify-backend/      # 📦 Sample Consumer Host Application
 └── README.md                      # This guide
```

---

## ⚡ Quick Start

### 1. Build and Install the Starter
```bash
cd main/backend/devify-auth-starter
mvn clean install -DskipTests
```

### 2. Configure Environment (`.env`)
Devify is 100% environment-driven. Copy [`.env.example`](file:///d:/devify/.env.example) to `.env`:
```bash
cp .env.example .env
```

### 3. Run with Docker Compose
Spin up PostgreSQL, Mailpit (mock SMTP), and the backend in one command:
```bash
docker compose up -d
```
- **Backend API:** `http://localhost:8080`
- **Mailpit Web UI (Email Viewer):** `http://localhost:8025`
- **PostgreSQL:** `localhost:5432`

### 4. Or Run Directly via Maven
```bash
cd main/backend/devify-backend
mvn spring-boot:run
```

---

## 🌐 API Reference

All `/auth` endpoints are also aliased to `/api/auth` for standard frontend convenience.

| Method | Path | Auth Required | Description |
| :--- | :--- | :---: | :--- |
| `POST` | `/auth/register` or `/users` | ❌ No | Register a new user account with email and password |
| `POST` | `/auth/login` | ❌ No | Authenticate user; returns JWT `accessToken` & `refreshToken` |
| `POST` | `/auth/refresh` | ❌ No | Rotate refresh token; returns fresh access & refresh tokens |
| `GET` | `/auth/me` or `/users/me` | ✅ Bearer JWT | Returns current authenticated user profile (`id`, `name`, `email`, `role`, `emailVerified`) |
| `POST` | `/auth/change-password` | ✅ Bearer JWT | Change password with old/new validation and auto-revocation of active sessions |
| `POST` | `/auth/logout` | ❌ No | Invalidate a single refresh token session |
| `GET` | `/auth/sessions` | ✅ Bearer JWT | List all active sessions for current user |
| `POST` | `/auth/logout-device` | ✅ Bearer JWT | Invalidate a specific device session by `sessionId` |
| `POST` | `/auth/logout-all` | ✅ Bearer JWT | Remote logout: Invalidate all active sessions for user |
| `GET` | `/auth/verify` | ❌ No | Verify email address via verification token |
| `POST` | `/auth/forgot-password` | ❌ No | Send password reset email link/token |
| `POST` | `/auth/reset-password` | ❌ No | Reset password using token and new password |
| `GET` | `/oauth2/authorization/google` | ❌ No | Initiate Google OAuth2 login flow |
| `GET` | `/oauth2/authorization/github` | ❌ No | Initiate GitHub OAuth2 login flow |

### 🔑 User Profile Example (`GET /auth/me`)

**Request Header:**
```http
Authorization: Bearer <your_access_token>
```

**Response (HTTP 200 OK):**
```json
{
  "id": 1,
  "name": "Jane Doe",
  "email": "jane@example.com",
  "role": "USER",
  "emailVerified": true
}
```

### 🔒 Change Password Example (`POST /auth/change-password`)

**Request Header:**
```http
Authorization: Bearer <your_access_token>
Content-Type: application/json
```

**Request Body:**
```json
{
  "currentPassword": "OldPassword123!",
  "newPassword": "NewStrongPassword456!"
}
```

**Response (HTTP 200 OK):**
```json
{
  "message": "Password changed successfully. Please log in again with your new password.",
  "success": true
}
```

### 📱 Active Sessions Example (`GET /auth/sessions`)

**Request Header:**
```http
Authorization: Bearer <your_access_token>
```

**Response (HTTP 200 OK):**
```json
[
  {
    "id": 14,
    "createdAt": "2026-09-26T20:00:00",
    "expiresAt": "2026-10-11T20:00:00",
    "revoked": false,
    "ipAddress": "192.168.1.100",
    "userAgent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36...",
    "deviceType": "Desktop"
  }
]
```

---

## 🌐 Out-of-the-Box CORS Support

Devify preconfigures CORS for modern frontend development servers with credentials support enabled.

### Default Allowed Origins:
- `http://localhost:5173` (Vite / Svelte / Vue)
- `http://localhost:3000` (Next.js / Create-React-App)
- `http://localhost:8080` (Local Host / Static Dev)
- `http://localhost:8082` (Secondary Dev Port)
- Plus any origin configured in `APP_FRONTEND_URL` or `devify.frontend-url`.

### Customizing CORS:
In your `.env` or `application.properties`:
```properties
# Comma-separated list of additional allowed origins
devify.cors.allowed-origins=https://myapp.com,https://staging.myapp.com,http://localhost:5173

# Allowed HTTP methods (defaults to GET, POST, PUT, DELETE, PATCH, OPTIONS)
devify.cors.allowed-methods=GET,POST,PUT,DELETE,PATCH,OPTIONS

# Allowed headers (defaults to Authorization, Content-Type, X-Requested-With, Accept, Origin, traceparent, X-Request-ID)
devify.cors.allowed-headers=*

# Allow cookies and credentials
devify.cors.allow-credentials=true
```

---

## ⚙️ Environment Configuration Reference (`.env`)

```env
# ==============================================================================
# 🚀 Devify Environment Configuration (.env)
# ==============================================================================

# Server
PORT=8080

# Application Identity & URLs
DEVIFY_NAME=Devify
APP_BASE_URL=http://localhost:8080
APP_FRONTEND_URL=http://localhost:5173

# CORS (Optional - defaults to common frontend dev ports)
DEVIFY_CORS_ALLOWED_ORIGINS=http://localhost:5173,http://localhost:3000,http://localhost:8080

# Rate Limiting (In-Memory Sliding Window)
DEVIFY_RATE_LIMIT_ENABLED=true
DEVIFY_RATE_LIMIT_MAX_REQUESTS=10
DEVIFY_RATE_LIMIT_WINDOW_SECONDS=60

# Automated Database Token Cleanup (Daily Purge)
DEVIFY_CLEANUP_ENABLED=true
DEVIFY_CLEANUP_CRON=0 0 3 * * ?

# Database (PostgreSQL / MySQL / Oracle — Falls back to in-memory H2 if omitted)
DB_URL=jdbc:postgresql://localhost:5432/devify
DB_USERNAME=postgres
DB_PASSWORD=your_db_password

# JWT Authentication (Required: minimum 32 characters / 256 bits)
JWT_SECRET=your_super_secret_jwt_key_at_least_32_characters_long
JWT_ISSUER=Devify
JWT_ACCESS_EXPIRATION=15m
JWT_REFRESH_EXPIRATION=15d

# Mail & Verification (SMTP)
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your_email@gmail.com
MAIL_PASSWORD=your_app_password
MAIL_FROM=noreply@devify.com

# Federated Authentication (Global Toggle & Redirect)
OAUTH2_ENABLED=true
OAUTH2_REDIRECT_URI=http://localhost:5173/oauth2/redirect

# Google OAuth2
GOOGLE_OAUTH_ENABLED=true
GOOGLE_CLIENT_ID=your_google_client_id.apps.googleusercontent.com
GOOGLE_CLIENT_SECRET=your_google_client_secret

# GitHub OAuth2
GITHUB_OAUTH_ENABLED=true
GITHUB_CLIENT_ID=your_github_client_id
GITHUB_CLIENT_SECRET=your_github_client_secret

# Observability & Distributed Tracing
LOG_PROVIDER=stdout
LOG_LEVEL_AUDIT=INFO
LOG_FILE=

# Remote Log Collector Endpoint (Optional: e.g. Loki, OTLP collector, Datadog, Splunk)
LOG_URL=https://logs-prod-us-central1.grafana.net/loki/api/v1/push
LOG_USER=your_collector_user_id
LOG_TOKEN=your_collector_api_token
```

---

## 📖 Project Documentation Index

*   **For Beginners**: If you are new to backend coding, start with the [🔰 Beginner's Guide](file:///d:/devify/docs/beginners_guide.md) to understand JWT tokens and OAuth2 flows through analogies.
*   **High-Level Design**: Refer to the [📐 High-Level Design (HLD)](file:///d:/devify/docs/hld.md) for system boundaries and data sequence diagrams.
*   **Low-Level Design**: Refer to the [📐 Low-Level Design (LLD)](file:///d:/devify/docs/lld.md) for package layouts, class specs, and database tables.
*   **API & Developer Setup**: Refer to the [🚀 Usage & Deployment Guide](file:///d:/devify/docs/how_to_use.md) for configuring Google/GitHub credentials and checking route request payloads.
