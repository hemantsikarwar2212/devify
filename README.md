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

### 3. Run with Docker Compose (Recommended)
Spin up PostgreSQL, Mailpit (mock SMTP), and the backend in one command:
```bash
docker compose up -d
```
- **Backend API:** `http://localhost:8080`
- **Mailpit Web UI (Email Viewer):** `http://localhost:8025` (view verification and password reset emails)
- **PostgreSQL:** `localhost:5432`

> **Note:** To use your own database (e.g. Supabase, Neon, AWS RDS), set `DB_URL` in `.env` and start services without the dockerized database:
> ```bash
> docker compose up -d backend mailpit
> ```

### 4. Or Run Manually via Maven
Start the host application:
```bash
cd main/backend/devify-backend
mvn spring-boot:run
```

### 5. Run Consumer Integration Tests
Verify endpoint policies, dynamic public paths matching, and role permissions:
```bash
cd main/backend/devify-backend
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

# Federated Authentication (Global Toggle & Redirect)
OAUTH2_ENABLED=true
OAUTH2_REDIRECT_URI=http://localhost:5173/oauth2/redirect

# Google OAuth2 (Toggle true/false & credentials)
GOOGLE_OAUTH_ENABLED=true
GOOGLE_CLIENT_ID=your_google_client_id.apps.googleusercontent.com
GOOGLE_CLIENT_SECRET=your_google_client_secret

# GitHub OAuth2 (Toggle true/false & credentials)
GITHUB_OAUTH_ENABLED=true
GITHUB_CLIENT_ID=your_github_client_id
GITHUB_CLIENT_SECRET=your_github_client_secret

# Observability & Distributed Tracing
# Provider-neutral: Works with OpenTelemetry (OTLP), Grafana Loki, Datadog, Splunk, CloudWatch, etc.
LOG_PROVIDER=stdout
LOG_LEVEL_AUDIT=INFO
LOG_FILE=

# Remote Log Collector Endpoint (Optional: e.g. Loki, OTLP collector, Datadog, Splunk)
LOG_URL=https://logs-prod-us-central1.grafana.net/loki/api/v1/push
LOG_USER=your_collector_user_id
LOG_TOKEN=your_collector_api_token
```

### 💡 Key Design Highlights:
* **Zero-Setup Database Fallback**: If `DB_URL` is omitted, Devify boots cleanly with an in-memory H2 database for zero-config testing.
* **Granular OAuth2 Provider Controls**: Enable or disable Google (`GOOGLE_OAUTH_ENABLED=false`) or GitHub (`GITHUB_OAUTH_ENABLED=false`) independently, or disable OAuth entirely (`OAUTH2_ENABLED=false`).
* **Universal Observability**: Devify is completely vendor-neutral. Emits W3C OpenTelemetry `traceparent` headers into SLF4J MDC and formats structured security audit logs in standard key-value `logfmt` compatible with **any** SIEM / aggregator (OpenTelemetry, Grafana Loki, Datadog, Splunk, Elastic/ELK, AWS CloudWatch). Optionally specify `LOG_URL` & `LOG_TOKEN` to route logs remotely.


---

## 📖 Project Documentation Index

*   **For Beginners**: If you are new to backend coding, start with the [🔰 Beginner's Guide](file:///d:/devify/docs/beginners_guide.md) to understand JWT tokens and OAuth2 flows through analogies.
*   **High-Level Design**: Refer to the [📐 High-Level Design (HLD)](file:///d:/devify/docs/hld.md) for system boundaries and data sequence diagrams.
*   **Low-Level Design**: Refer to the [📐 Low-Level Design (LLD)](file:///d:/devify/docs/lld.md) for package layouts, class specs, and database tables.
*   **API & Developer Setup**: Refer to the [🚀 Usage & Deployment Guide](file:///d:/devify/docs/how_to_use.md) for configuring Google/GitHub credentials and checking route request payloads.
