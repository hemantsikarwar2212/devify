# Design Specification: Embedded Setup UI, Auth Pages & OTP Subsystem

**Date:** 2026-09-09  
**Target Module:** `devify-auth-starter` (with consumer verification in `devify-backend`)  
**Status:** Validated Design / Pending Implementation  

---

## 1. Executive Summary & Goals

Devify aims to be a **zero-friction, full-bundle authentication starter** for Spring Boot 3.4. When developers add `devify-auth-starter` as a Maven dependency, they receive:
1. **First-Class OTP (One-Time Password) Functionality:**
   - 6-digit numeric OTP generation, hashed storage, TTL expiration (10 min), and brute-force attempt throttling.
   - Dual-mode verification: Users can click an email link OR enter a 6-digit OTP code.
   - Dual-mode password reset: Reset via link OR via `{ email, otp, newPassword }`.
2. **Embedded Setup & Environment Wizard (`/devify/setup`):**
   - Interactive web UI served directly from the starter JAR (zero npm/Node runtime overhead).
   - Live testing of Database (Postgres/H2/MySQL) and SMTP Email (Mailpit/Gmail/SES).
   - Interactive toggles for Google & GitHub OAuth2 with automatic redirect URI display.
   - One-click `.env` generator (Copy, Download, or Save directly to the host project root).
3. **Prebuilt, Drop-In Auth Pages (`/auth/*`):**
   - Modern, responsive, glassmorphic UI served from the starter:
     - `/auth/login`: Credentials + OAuth buttons.
     - `/auth/register`: User sign-up.
     - `/auth/verify`: 6-digit interactive OTP input screen with countdown & resend button.
     - `/auth/forgot-password` & `/auth/reset-password`: OTP-powered recovery.

---

## 2. Architecture & Static Asset Serving in Maven JAR

Spring Boot automatically serves classpath static assets found in `src/main/resources/static/` or `META-INF/resources/` of any library JAR on the runtime classpath.

```
devify-auth-starter.jar
├── META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
├── com/example/devify_backend/
│   ├── otp/                          <-- NEW: OTP Subsystem
│   │   ├── service/OtpService.java
│   │   ├── util/OtpGenerator.java
│   │   ├── dto/VerifyOtpRequest.java
│   │   └── dto/ResetPasswordOtpRequest.java
│   ├── setup/                        <-- NEW: Setup Wizard Controller
│   │   └── controller/DevifySetupController.java
│   ├── config/AppProperties.java     <-- Updated: OTP & UI properties
│   └── security/SecurityConfig.java  <-- Updated: Public paths for /auth/**, /devify/**
└── static/
    ├── devify/
    │   ├── index.html                <-- Setup Wizard (/devify/setup)
    │   ├── setup.css
    │   └── setup.js
    └── auth/
        ├── login.html                <-- /auth/login
        ├── register.html             <-- /auth/register
        ├── verify.html               <-- /auth/verify (OTP 6-box input)
        └── reset-password.html       <-- /auth/reset-password
```

---

## 3. Detailed Subsystem Specifications

### Subsystem 1: Cryptographic OTP Engine

#### 1. OTP Generation & Storage
- **Generator:** `OtpGenerator` uses `java.security.SecureRandom` to generate unbiased, 6-digit numeric strings (`String.format("%06d", random.nextInt(1000000))`).
- **Storage & Security:**
  - OTPs are stored in the database hashed using SHA-256 (never plaintext).
  - Lifespan: Default 10 minutes (`devify.otp.expiration=10m`).
  - Max Attempts: 5 attempts (`devify.otp.max-attempts=5`). Each failed guess increments counter; reaching the limit invalidates the OTP immediately.
- **Data Model:**
  - Stored in dedicated table `email_verification_otps` and `password_reset_otps` (or integrated into tokens) with fields:
    `id` (UUID), `user_id`, `otp_hash` (VARCHAR 64), `created_at`, `expires_at`, `attempts` (INT), `verified_at`, `revoked` (BOOLEAN).

#### 2. REST Endpoints
- `POST /api/auth/verify-otp`
  - Body: `{ "email": "user@example.com", "otp": "492018" }`
  - Success: `200 OK` + verification confirmation, marks user `emailVerified = true`.
- `POST /api/auth/resend-otp`
  - Body: `{ "email": "user@example.com" }`
  - Rate-limited (minimum 60s between resends). Sends updated OTP email.
- `POST /api/auth/reset-password-otp`
  - Body: `{ "email": "user@example.com", "otp": "492018", "newPassword": "NewPassword123!" }`
  - Success: `200 OK` + invalidates OTP, updates password, revokes active sessions.

#### 3. Email Notification Template
Email sent to the user shows:
- Prominent **6-digit verification code** badge: `[ 4 9 2 0 1 8 ]` (expires in 10 minutes).
- Alternative one-click verification link below the code.

---

### Subsystem 2: Embedded Setup Wizard (`/devify/setup`)

#### 1. Backend Controller (`DevifySetupController`)
Guarded by `@ConditionalOnProperty(prefix = "devify.ui", name = "setup-enabled", havingValue = "true", matchIfMissing = true)`.
- `GET /devify/api/status`:
  - Returns current environment health (is DB connected, is Mail configured, active OAuth providers, active profile).
- `POST /devify/api/test-db`:
  - Tests a dynamic JDBC connection string with given username/password, returns `200 OK` with latency or `400 Bad Request` with exact error message.
- `POST /devify/api/test-mail`:
  - Attempts to send a test message using provided host, port, username, password.
- `POST /devify/api/generate-env`:
  - Takes JSON form state, formats it into standardized `.env` format.
- `POST /devify/api/save-env`:
  - Writes generated `.env` file to the working directory root.

#### 2. Visual Wizard Features
- Responsive, dark-mode/light-mode UI with modern glassmorphism.
- Tabs:
  1. **Database:** Dialect selector (Postgres, MySQL, H2), connection tester.
  2. **Security & JWT:** Key generator button (creates cryptographically secure 256-bit secret), token TTL sliders.
  3. **OAuth2:** Google & GitHub toggles, Client ID & Secret fields, copyable redirect URI badges.
  4. **Email / SMTP:** Presets for Mailpit (local), Gmail, SendGrid, Amazon SES. "Send Test Email" modal.
  5. **OTP Configuration:** Length (6 digits), TTL (minutes), Max attempt limits.
  6. **Observability:** Provider toggle (stdout / Loki / OTLP).
  7. **Export Dock:** Sticky bottom bar with "Copy to Clipboard", "Download .env", and "Save to Local Project".

---

### Subsystem 3: Prebuilt Auth Pages (`/auth/*`)

1. **`/auth/login`**:
   - Clean credentials card (email, password, show/hide password).
   - "Remember Me" toggle and "Forgot Password?" link.
   - Google & GitHub OAuth2 login buttons (only displayed if corresponding provider is enabled in config).
   - Handles token storage in `localStorage` / cookie and redirects to `APP_FRONTEND_URL`.
2. **`/auth/register`**:
   - Full name, email, password, confirm password.
   - Real-time password strength meter (length, uppercase, number, special char).
   - Submits to `POST /api/auth/register`, redirects to `/auth/verify?email=...`.
3. **`/auth/verify`**:
   - Modern 6-box digit input with auto-focus advance, paste support (`Ctrl+V` distributes all 6 digits), and backspace auto-rewind.
   - 10-minute visual countdown timer.
   - "Resend Code" button with 60s cooldown.
   - Fallback button: "Verify via email link".
4. **`/auth/forgot-password` & `/auth/reset-password`**:
   - Step 1: Input email to receive OTP.
   - Step 2: Input 6-digit OTP + New Password.

---

## 4. Configuration Properties (`AppProperties`)

```java
// Under devify.ui:
devify.ui.enabled=true           // Global toggle for all embedded UI
devify.ui.setup-enabled=true     // Toggle for /devify/setup (disable in production)

// Under devify.otp:
devify.otp.length=6              // Number of digits (default 6)
devify.otp.expiration=10m        // TTL for OTP
devify.otp.max-attempts=5        // Brute force protection limit
devify.otp.resend-cooldown=60s   // Cooldown between resend requests
```

---

## 5. Security & Isolation

1. **Production Guardrails:**
   - In production environments (`SPRING_PROFILES_ACTIVE=prod`), `devify.ui.setup-enabled` can be defaulted to `false` or locked so server credentials cannot be read or overwritten.
2. **CORS & Public Paths:**
   - `/auth/**`, `/devify/**`, `/api/auth/verify-otp`, `/api/auth/resend-otp`, `/api/auth/reset-password-otp` are added to public permits in `SecurityConfig`.
3. **Brute Force Protection:**
   - OTP attempts are tracked per code. After 5 incorrect submissions, the OTP is revoked.

---

## 6. Testing Strategy

1. **Unit Tests:**
   - `OtpGeneratorTest`: Tests 6-digit length, numeric format, randomness distribution.
   - `OtpServiceTest`: Tests creation, expiration, failed attempt lockout, and verification.
2. **Integration Tests:**
   - `OtpIntegrationTest`: Full flow from registration -> OTP email -> `POST /api/auth/verify-otp` -> user verified.
   - `PasswordResetOtpIntegrationTest`: Request OTP -> verify & update password -> login with new password.
   - `SetupControllerTest`: Test status endpoint, dynamic DB ping, and env generator.
3. **Static Resource Tests:**
   - MockMvc test asserting `GET /devify/setup`, `GET /auth/login`, `GET /auth/verify` return `200 OK` and HTML content type.
