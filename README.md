# 🛡️ Devify Authentication Workspace

Devify is a modular, secure, and reusable authentication starter framework built with **Spring Boot 3.4.2** and **Spring Security 6.x**. It allows developers to drop in username/password registration, email verification, session-backed token rotation, and Google/GitHub OAuth2 logins into any Spring Boot application instantly.

---

## 📂 Workspace Structure

```
devify/
 ├── docs/                          # Architecture and Usage documentation
 │    ├── beginners_guide.md        # 🔰 Concepts explained with analogies
 │    ├── hld.md                    # 📐 High-Level architecture and flows
 │    ├── lld.md                    # 📐 Class package diagrams and database schemas
 │    └── how_to_use.md             # 🚀 Setup, developer credentials, and API routes
 ├── main/
 │    └── backend/
 │         ├── devify-auth-starter/ # 📦 Reusable Spring Boot Auto-Configuration Starter
 │         └── devify-backend/      # 📦 Sample Consumer Host Application
 └── README.md                      # This landing guide
```

---

## 🚀 Quick Start Guide

### 1. Build and Publish the Starter
First, compile and install the starter library module to your local Maven repository cache:
```bash
cd main/backend/devify-auth-starter
mvn clean install
```
This runs 96 test cases verifying JWT verification, OAuth callback mapping, sliding sessions, and OpenTelemetry trace propagation.

### 2. Configure Environment (`.env`)
Devify is 100% environment-driven. Simply copy the root [`.env.example`](file:///d:/devify/.env.example) to `.env`:
```bash
cp .env.example .env
```

### 3. Run the Consumer Backend App
Start the host application:
```bash
cd ../devify-backend
mvn spring-boot:run
```
This starts the web server on port `8080` with secure-by-default endpoints.

### 4. Run Consumer Integration Tests
Verify endpoint policies, dynamic public paths matching, and role permissions:
```bash
mvn clean test
```

---

## ⚙️ Environment Configuration Reference (`.env`)

Here is the complete template of supported environment variables for zero-code deployments:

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

# Federated Authentication (Google OAuth2 — Optional)
GOOGLE_CLIENT_ID=your_google_client_id.apps.googleusercontent.com
GOOGLE_CLIENT_SECRET=your_google_client_secret

# Federated Authentication (GitHub OAuth2 — Optional)
GITHUB_CLIENT_ID=your_github_client_id
GITHUB_CLIENT_SECRET=your_github_client_secret
OAUTH2_REDIRECT_URI=http://localhost:5173/oauth2/redirect

# Grafana Loki Observability (Optional: Grafana Cloud / local Loki)
LOKI_URL=https://logs-prod-us-central1.grafana.net/loki/api/v1/push
LOKI_USER=your_loki_user_id
LOKI_TOKEN=your_grafana_api_token
LOG_LEVEL_AUDIT=INFO
```

### 💡 Key Design Highlights:
* **Zero-Setup Database Fallback**: If `DB_URL` is omitted, Devify boots cleanly with an in-memory H2 database for zero-config testing.
* **Optional OAuth2 Providers**: If `GOOGLE_CLIENT_ID` or `GITHUB_CLIENT_ID` are left empty, local email/password authentication functions without startup errors.
* **Built-in Grafana & OpenTelemetry**: Automatically injects W3C `traceparent` headers into SLF4J MDC and formats domain audit logs in native `logfmt`. Provide `LOKI_URL` & `LOKI_TOKEN` to route logs to Grafana Loki.


---

## 📖 Project Documentation Index

*   **For Beginners**: If you are new to backend coding, start with the [🔰 Beginner's Guide](file:///d:/devify/docs/beginners_guide.md) to understand JWT tokens and OAuth2 flows through analogies.
*   **High-Level Design**: Refer to the [📐 High-Level Design (HLD)](file:///d:/devify/docs/hld.md) for system boundaries and data sequence diagrams.
*   **Low-Level Design**: Refer to the [📐 Low-Level Design (LLD)](file:///d:/devify/docs/lld.md) for package layouts, class specs, and database tables.
*   **API & Developer Setup**: Refer to the [🚀 Usage & Deployment Guide](file:///d:/devify/docs/how_to_use.md) for configuring Google/GitHub credentials and checking route request payloads.
