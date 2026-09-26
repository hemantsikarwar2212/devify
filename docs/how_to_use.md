# 🚀 Usage & Deployment Guide — Devify Backend & Starter

This guide outlines setup requirements, environment configuration, Google/GitHub console setups, building procedures, and API specifications.

---

## 1. Prerequisites

To run this backend, ensure your environment meets the following requirements:
*   **Java**: JDK 17 or higher
*   **Build Tool**: Apache Maven 3.6+
*   **Database**: H2 (In-memory default for local demo/testing) or PostgreSQL 14+ (Production)
*   **IDE**: VS Code or IntelliJ IDEA with Lombok plugin installed

---

## 2. Local Environment Setup

The application reads database secrets, JWT signers, and mail credentials from environment variables. 

### Step 1: Initialize `.env`
In the [devify-backend root](file:///d:/devify/main/backend/devify-backend/src/) or project root, create a `.env` file (or copy from `.env.example`). When publishing to Maven, consumers only need to set these environment variables:

```env
# Server Configuration
PORT=8080

# Database Settings (PostgreSQL / MySQL / fallback to H2 if omitted)
DB_URL=jdbc:postgresql://localhost:5432/devify
DB_USERNAME=your_postgres_username
DB_PASSWORD=your_postgres_password

# Authentication (Access Token Key - must be at least 256 bits/32 bytes long)
JWT_SECRET=your_strong_access_signing_key_32_bytes_long
JWT_ISSUER=Devify
JWT_ACCESS_EXPIRATION=15m
JWT_REFRESH_EXPIRATION=15d

# Mail configuration
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your_gmail_address@gmail.com
MAIL_PASSWORD=your_gmail_app_password
MAIL_FROM=noreply@devify.com

# Federated Authentication (Global & Provider Toggles)
OAUTH2_ENABLED=true
GOOGLE_OAUTH_ENABLED=true
GOOGLE_CLIENT_ID=your_google_client_id.apps.googleusercontent.com
GOOGLE_CLIENT_SECRET=GOCSPX-your_google_client_secret

GITHUB_OAUTH_ENABLED=true
GITHUB_CLIENT_ID=your_github_client_id
GITHUB_CLIENT_SECRET=your_github_client_secret

# Devify Host routing
APP_BASE_URL=http://localhost:8080
APP_FRONTEND_URL=http://localhost:5173
OAUTH2_REDIRECT_URI=http://localhost:5173/oauth2/redirect

# Observability & Logging (Supports OpenTelemetry, Loki, Datadog, Splunk, Elastic, etc.)
LOG_PROVIDER=stdout
LOG_URL=https://logs-prod-us-central1.grafana.net/loki/api/v1/push
LOG_USER=your_collector_user_id
LOG_TOKEN=your_collector_api_token
LOKI_URL=
LOKI_USER=
LOKI_TOKEN=
```

---

## 3. Configuring Social Developer Credentials

### 🌐 Google Sign-In Setup
1.  Open the [Google Cloud Console](https://console.cloud.google.com/).
2.  Navigate to **API & Services** -> **OAuth Consent Screen**:
    *   Configure the application name, support email, and developer email.
    *   Add standard scopes: `.../auth/userinfo.email`, `.../auth/userinfo.profile`, `openid`.
3.  Navigate to **Credentials** -> **Create Credentials** -> **OAuth Client ID**:
    *   Select **Web Application** as application type.
    *   Add **Authorized Javascript Origins**: `http://localhost:8080` & `http://localhost:5173`
    *   Add **Authorized Redirect URIs**: `http://localhost:8080/login/oauth2/code/google`
4.  Copy the generated **Client ID** and **Client Secret** into your `.env` file.

### 🌐 GitHub Sign-In Setup
1.  Log in to your GitHub account and navigate to **Settings** -> **Developer Settings** -> **OAuth Apps**.
2.  Click **New OAuth App**:
    *   **Application Name**: `Devify Backend`
    *   **Homepage URL**: `http://localhost:8080`
    *   **Authorization callback URL**: `http://localhost:8080/login/oauth2/code/github`
3.  Click **Register Application**, generate a new **Client Secret**, and copy both `Client ID` and `Client Secret` into your `.env` file.

---

## 4. Building and Running the Application

Because Devify is modularized, we first publish the starter dependency, then run the consumer backend:

### 📋 Step 1: Install `devify-auth-starter`
From the starter directory `d:\devify\main\backend\devify-auth-starter`, run the following command to compile and install the starter library JAR into your local `.m2` repository cache:
```powershell
mvn clean install
```

### 📋 Step 2: Compile & Run `devify-backend`
From the backend directory `d:\devify\main\backend\devify-backend`, compile and launch the sample application:
```powershell
# Compile the application
mvn clean compile

# Start the Spring Boot web application locally
mvn spring-boot:run

# Run the integration and security test suite
mvn clean test
```

---

## 5. API Endpoint Specifications

### 🌐 Direct Authentication API

#### 1. Registration
*   **Routes**: `POST /auth/register` or `POST /users` (PermitAll)
*   **Request Payload**:
    ```json
    {
      "name": "Alex Mercer",
      "email": "alex@example.com",
      "password": "StrongPassword123!"
    }
    ```
*   **Success Response** (HTTP 201 Created):
    ```json
    {
      "id": 1,
      "name": "Alex Mercer",
      "email": "alex@example.com",
      "role": "USER",
      "enabled": false,
      "emailVerified": false
    }
    ```

#### 2. Verify Email
*   **Route**: `GET /auth/verify?token=<VerificationToken>` (PermitAll)
*   **Success Response** (HTTP 200 OK):
    ```json
    {
      "message": "Email verified successfully",
      "success": true
    }
    ```

#### 3. Login
*   **Route**: `POST /auth/login` (PermitAll)
*   **Request Payload**:
    ```json
    {
      "email": "alex@example.com",
      "password": "StrongPassword123!"
    }
    ```
*   **Success Response** (HTTP 200 OK):
    ```json
    {
      "accessToken": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ...",
      "refreshToken": "48b6dc42-1e96-419b-bfab-8c9e0132b49e"
    }
    ```

#### 4. Refresh Token Rotation
*   **Route**: `POST /auth/refresh` (PermitAll)
*   **Request Payload**:
    ```json
    {
      "refreshToken": "48b6dc42-1e96-419b-bfab-8c9e0132b49e"
    }
    ```
*   **Success Response** (HTTP 200 OK): Returns a new access token and a rotated refresh token UUID.

#### 5. Get Current User Profile
*   **Routes**: `GET /auth/me` or `GET /users/me` (Bearer JWT required)
*   **Headers**: `Authorization: Bearer <access_token>`
*   **Success Response** (HTTP 200 OK):
    ```json
    {
      "id": 1,
      "name": "Alex Mercer",
      "email": "alex@example.com",
      "role": "USER",
      "emailVerified": true
    }
    ```

#### 6. Change Password
*   **Route**: `POST /auth/change-password` (Bearer JWT required)
*   **Headers**: `Authorization: Bearer <access_token>`
*   **Request Payload**:
    ```json
    {
      "currentPassword": "StrongPassword123!",
      "newPassword": "BrandNewPassword456!"
    }
    ```
*   **Success Response** (HTTP 200 OK):
    ```json
    {
      "message": "Password changed successfully. Please log in again with your new password.",
      "success": true
    }
    ```
*   **Security Behavior**: Automatically revokes all existing refresh token sessions across all devices.

#### 7. Logout
*   **Route**: `POST /auth/logout` (PermitAll)
*   **Request Payload**:
    ```json
    {
      "refreshToken": "48b6dc42-1e96-419b-bfab-8c9e0132b49e"
    }
    ```
*   **Success Response** (HTTP 200 OK): `"Logged out successfully"`

---

### 🌐 Social OAuth2 Authentication API

#### 1. OAuth2 Consent Redirection
*   **Routes**: 
    *   Google: `GET /oauth2/authorization/google`
    *   GitHub: `GET /oauth2/authorization/github`
*   **Description**: Redirect the client browser to either of these endpoints to initiate the OAuth2 consent screen.

#### 2. Callback Handoff (Transient Cookies Extraction)
*   **Landing Route**: `http://localhost:5173/oauth2/redirect` (Configured in `OAUTH2_REDIRECT_URI`)
*   **Security Mechanism**: Instead of appending tokens in query parameters, Devify sets short-lived, transient cookies before performing the redirect:
    *   `access_token`: access token JWT string (Expires in 60s, `httpOnly=false`).
    *   `refresh_token`: refresh token UUID string (Expires in 60s, `httpOnly=false`).
*   **Frontend Action**: The frontend client reads these cookies, stores them securely in memory or local storage, and clears/discards the transient cookies immediately.

---

### 🌐 Session Management API (Requires Bearer Token)

#### 1. List Active Sessions
*   **Route**: `GET /auth/sessions` (Bearer JWT required)
*   **Success Response** (HTTP 200 OK):
    ```json
    [
      {
        "id": 12,
        "createdAt": "2026-08-29T21:00:00",
        "expiresAt": "2026-09-13T21:00:00",
        "revoked": false,
        "ipAddress": "192.168.1.10",
        "userAgent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)...",
        "deviceType": "Desktop"
      }
    ]
    ```

#### 2. Revoke Device Session
*   **Route**: `POST /auth/logout-device` (Bearer JWT required)
*   **Request Payload**:
    ```json
    {
      "sessionId": 12
    }
    ```
*   **Success Response** (HTTP 200 OK): `"Session logged out successfully"`

#### 3. Remote Logout (Logout All Devices)
*   **Route**: `POST /auth/logout-all` (Bearer JWT required)
*   **Success Response** (HTTP 200 OK): `"Logged out from all devices"`

---

## 6. Observability & Logging (OpenTelemetry & Grafana)

Devify includes a built-in SLF4J audit logging facade and W3C OpenTelemetry distributed tracing filter that work with zero extra external dependencies.

### 📋 Configuration via `application.properties`

In your consumer application's `application.properties`:

```properties
# OpenTelemetry & Grafana Loki / Tempo trace correlation log pattern
logging.pattern.level=%5p [${spring.application.name:devify},%X{traceId:-},%X{spanId:-},%X{user:-}]

# Enable domain audit logging at INFO level
logging.level.devify.auth.audit=${LOG_LEVEL_AUDIT:INFO}

# Dynamic Grafana Loki endpoint & credentials (configured via .env or system environment)
devify.loki.url=${LOKI_URL:${GRAFANA_LOKI_URL:}}
devify.loki.user=${LOKI_USER:${GRAFANA_LOKI_USER:}}
devify.loki.token=${LOKI_TOKEN:${GRAFANA_LOKI_TOKEN:}}
```

### 🔍 Distributed Tracing Headers

Every request automatically carries trace context in SLF4J MDC and HTTP response headers:

| Header | Description | Example Value |
| :--- | :--- | :--- |
| `traceparent` | W3C OpenTelemetry format (`00-<trace_id>-<span_id>-<flags>`) | `00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01` |
| `X-Request-ID` | Correlation ID / Trace ID | `4bf92f3577b34da6a3ce929d0e0e4736` |

*   **Ingestion**: If an upstream reverse proxy (Envoy, Nginx) or OpenTelemetry agent passes a `traceparent` or `X-Request-ID` header, Devify propagates it. If absent, Devify generates a 128-bit hex UUID.
*   **MDC Keys**: Automatically populated with `traceId`, `spanId`, `requestId`, and `user` (once authenticated).

### 📊 Grafana Loki Audit Log Format

Security audit events are formatted in `logfmt` key-value pairs, which are indexed into queryable labels by Grafana Loki:

```log
INFO [devify-backend,4bf92f3577b34da6a3ce929d0e0e4736,00f067aa0ba902b7,alex@example.com] devify.auth.audit : event=LOGIN_SUCCESS user="alex@example.com" provider="LOCAL" ip="127.0.0.1"
WARN [devify-backend,e8a10f92b7c44e99a712f518e98716a2,91a24bc102e381f5,] devify.auth.audit : event=LOGIN_FAILURE user="alex@example.com" reason="Bad credentials" ip="192.168.1.50"
```

In Grafana Loki, query directly by:
`{app="devify-backend"} | logfmt | event="LOGIN_SUCCESS"`

---

## 7. Rate Limiting Protection

Devify includes a high-performance, in-memory sliding-window rate limiting filter (`RateLimitFilter`) positioned before Spring Security (`@Order(Ordered.HIGHEST_PRECEDENCE + 1)`).

### 📋 Configuration via `application.properties`
```properties
# Enable or disable rate limiting (defaults to true)
devify.rate-limit.enabled=true

# Maximum allowed requests per IP within the time window (default: 10)
devify.rate-limit.max-requests=10

# Sliding time window duration in seconds (default: 60)
devify.rate-limit.window-seconds=60
```

### 🛡️ Protected Endpoints
Rate limiting monitors client IP addresses (including reverse proxy `X-Forwarded-For` headers) across sensitive endpoints:
* `/auth/login` and `/api/auth/login`
* `/auth/register` and `/api/auth/register`
* `/users` (POST)
* `/auth/forgot-password`
* `/auth/resend-verification`
* `/auth/verify`

### 🔍 Response Headers & 429 Status
Requests within the limit return standard rate limiting headers:
* `X-RateLimit-Limit`: Maximum requests permitted per window.
* `X-RateLimit-Remaining`: Remaining requests available in the current window.

When the limit is breached, the filter immediately short-circuits the request with **HTTP 429 Too Many Requests**:
```http
HTTP/1.1 429 Too Many Requests
Content-Type: application/json
Retry-After: 45
X-RateLimit-Limit: 10
X-RateLimit-Remaining: 0

{
  "status": 429,
  "message": "Too many requests. Please try again in 45 seconds.",
  "retryAfter": 45
}
```

---

## 8. Automated Database Cleanup & Token Eviction

Devify includes a scheduled database maintenance service (`TokenCleanupService`) that automatically purges expired records to prevent database bloat over time.

### 📋 Configuration via `application.properties`
```properties
# Enable or disable automated token cleanup (defaults to true)
devify.cleanup.enabled=true

# Cron expression for scheduled execution (defaults to daily at 3:00 AM)
devify.cleanup.cron=0 0 3 * * ?
```

### 🧹 Purged Tables
* `sessions`: Records where `expires_at < NOW()`.
* `email_verification_tokens`: Records where `expires_at < NOW()`.
* `password_reset_tokens`: Records where `expires_at < NOW()`.

All three tables feature B-tree indexes on `expires_at` (`idx_sessions_expires_at`, `idx_email_verification_tokens_expires_at`, `idx_password_reset_tokens_expires_at`), ensuring fast index range deletes without table locks.


