# Embedded Setup UI, Prebuilt Auth Pages & OTP Subsystem Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Provide an out-of-the-box full-bundle authentication starter featuring a cryptographic 6-digit OTP engine, an embedded web-based Setup Wizard (`/devify/setup`) to configure and export `.env`, and prebuilt glassmorphic auth screens (`/auth/*`) served directly from the starter JAR.

**Architecture:** 
- The starter provides a dual-mode OTP + Link verification and password reset engine with SHA-256 hashed storage and brute-force protection.
- Spring Boot automatically serves static HTML/CSS/JS assets placed in `src/main/resources/static/` of the starter JAR, introducing zero Node.js/npm runtime dependencies.
- A dedicated `DevifySetupController` provides dynamic DB connection testing, test email dispatch, and `.env` generation/saving.

**Tech Stack:** Java 17, Spring Boot 3.4.2, Spring Security 6, Spring Data JPA, Jakarta Mail, Vanilla HTML5/CSS3/ES6 (bundled zero-dependency UI).

**Spec:** [2026-09-09-embedded-ui-and-otp-design.md](file:///d:/devify/docs/superpowers/specs/2026-09-09-embedded-ui-and-otp-design.md)

## Global Constraints
- All code changes strictly in `devify-auth-starter` (and consumer tests in `devify-backend`).
- All existing 105 tests must continue to pass (backward compatibility for token links).
- Zero Node.js or npm dependencies at application runtime.
- OTPs must be 6 digits, cryptographically random, hashed via SHA-256, and rate-limited.

---

### Task 1: OTP Core Engine & Entity Storage

**Files:**
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/otp/util/OtpGenerator.java`
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/otp/entity/EmailVerificationOtp.java`
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/otp/repository/EmailVerificationOtpRepository.java`
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/otp/service/OtpService.java`
- Test: `main/backend/devify-auth-starter/src/test/java/com/example/devify_backend/otp/OtpServiceTest.java`

- [ ] **Step 1: Write failing test for OtpGenerator and OtpService**
- [ ] **Step 2: Run test to verify it fails**
- [ ] **Step 3: Implement OtpGenerator, EmailVerificationOtp entity, and OtpService**
- [ ] **Step 4: Run tests to verify they pass**
- [ ] **Step 5: Commit changes**

---

### Task 2: Password Reset OTP Flow

**Files:**
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/otp/entity/PasswordResetOtp.java`
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/otp/repository/PasswordResetOtpRepository.java`
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/passwordreset/service/PasswordResetService.java`
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/otp/dto/ResetPasswordOtpRequest.java`
- Test: `main/backend/devify-auth-starter/src/test/java/com/example/devify_backend/otp/PasswordResetOtpTest.java`

- [ ] **Step 1: Write failing test for password reset with OTP**
- [ ] **Step 2: Run test to verify it fails**
- [ ] **Step 3: Implement PasswordResetOtp entity and PasswordResetService OTP verification**
- [ ] **Step 4: Run tests to verify they pass**
- [ ] **Step 5: Commit changes**

---

### Task 3: Dual-Mode Email Templates (OTP Code + Direct Link)

**Files:**
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/mail/service/MailService.java`
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/verification/service/VerificationService.java`
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/passwordreset/service/PasswordResetService.java`

- [ ] **Step 1: Write test asserting MailService email content contains both 6-digit OTP code and verification link**
- [ ] **Step 2: Update HTML email templates in MailService with styled OTP code badge**
- [ ] **Step 3: Wire OtpService into VerificationService and PasswordResetService to generate OTP alongside token**
- [ ] **Step 4: Run all verification and password reset tests to ensure 100% pass rate**
- [ ] **Step 5: Commit changes**

---

### Task 4: OTP REST Endpoints & Security Permitted Paths

**Files:**
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/otp/dto/VerifyOtpRequest.java`
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/otp/dto/ResendOtpRequest.java`
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/otp/controller/OtpController.java`
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/security/SecurityConfig.java`

- [ ] **Step 1: Write failing integration test for `POST /api/auth/verify-otp` and `POST /api/auth/reset-password-otp`**
- [ ] **Step 2: Implement OtpController and register public paths in SecurityConfig**
- [ ] **Step 3: Run integration tests to verify successful 200 OK responses**
- [ ] **Step 4: Commit changes**

---

### Task 5: Devify Setup Wizard Backend Controller (`DevifySetupController`)

**Files:**
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/setup/controller/DevifySetupController.java`
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/setup/dto/TestDbRequest.java`
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/setup/dto/TestMailRequest.java`
- Test: `main/backend/devify-auth-starter/src/test/java/com/example/devify_backend/setup/DevifySetupControllerTest.java`

- [ ] **Step 1: Write unit tests for `/devify/api/status`, `/devify/api/test-db`, `/devify/api/test-mail`, and `/devify/api/save-env`**
- [ ] **Step 2: Implement DevifySetupController with connection testers and .env generator**
- [ ] **Step 3: Run tests to verify they pass**
- [ ] **Step 4: Commit changes**

---

### Task 6: Embedded Setup Wizard Frontend (`/devify/setup`)

**Files:**
- Create: `main/backend/devify-auth-starter/src/main/resources/static/devify/index.html`
- Create: `main/backend/devify-auth-starter/src/main/resources/static/devify/setup.css`
- Create: `main/backend/devify-auth-starter/src/main/resources/static/devify/setup.js`

- [ ] **Step 1: Build modern, responsive setup wizard UI with tabs for Database, JWT, OAuth, Mail, OTP, and Observability**
- [ ] **Step 2: Connect interactive buttons to `/devify/api/*` endpoints (Test DB, Test Mail, Key Generator, Copy/Download/Save .env)**
- [ ] **Step 3: Verify static resource serving via MockMvc test**
- [ ] **Step 4: Commit changes**

---

### Task 7: Prebuilt Auth UI Bundle (`/auth/*`)

**Files:**
- Create: `main/backend/devify-auth-starter/src/main/resources/static/auth/login.html`
- Create: `main/backend/devify-auth-starter/src/main/resources/static/auth/register.html`
- Create: `main/backend/devify-auth-starter/src/main/resources/static/auth/verify.html` (6-box interactive OTP input)
- Create: `main/backend/devify-auth-starter/src/main/resources/static/auth/reset-password.html`
- Create: `main/backend/devify-auth-starter/src/main/resources/static/auth/auth.css`
- Create: `main/backend/devify-auth-starter/src/main/resources/static/auth/auth.js`

- [ ] **Step 1: Implement responsive glassmorphic authentication pages connecting to `/api/auth/*`**
- [ ] **Step 2: Add interactive OTP input field behavior (auto-advance, backspace rewind, paste distribution, countdown timer)**
- [ ] **Step 3: Verify pages load properly with 200 OK**
- [ ] **Step 4: Commit changes**

---

### Task 8: Verification & Consumer Application Smoke Test

**Files:**
- Test: `main/backend/devify-backend/src/test/java/com/example/devify_backend/consumer/ConsumerSecurityIntegrationTest.java`

- [ ] **Step 1: Run `mvn clean install` in `devify-auth-starter` (all tests passing)**
- [ ] **Step 2: Run `mvn clean test` in `devify-backend` consumer application**
- [ ] **Step 3: Confirm all 100+ tests pass with zero regressions**
