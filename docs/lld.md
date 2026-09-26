# 📐 Low-Level Design (LLD) — Devify Authentication System

This document outlines the detailed class specs, package structures, database schemas, and implementation algorithms.

---

## 1. Database Schema Specifications

The schema is built on PostgreSQL (Production) and H2 (Testing). Relationships are configured using JPA/Hibernate mappings:

```
  ┌─────────────────────────┐
  │          users          │
  ├─────────────────────────┤
  │ id          (BIGINT, PK)│
  │ email     (VARCHAR, UQ) │
  │ password      (VARCHAR) │
  │ name          (VARCHAR) │
  │ role          (VARCHAR) │
  │ enabled       (BOOLEAN) │
  │ email_verified(BOOLEAN) │
  │ created_at  (TIMESTAMP) │
  │ updated_at  (TIMESTAMP) │
  └─────────────────────────┘
        │            │
        │ 1          │ 1
        │            │
        │ *          └─────────────────────────────┐
        │                                          │
  ┌─────┴───────────────────┐                      │
  │        sessions         │                      │ *
  ├─────────────────────────┤            ┌─────────┴───────────────┐
  │ id          (BIGINT, PK)│            │     oauth_identities    │
  ├─────────────────────────┤            ├─────────────────────────┤
  │ user_id    (BIGINT, FK) │            │ id          (BIGINT, PK)│
  │ refresh_token(VARCHAR,UQ)            │ user_id    (BIGINT, FK) │
  │ created_at  (TIMESTAMP) │            │ provider      (VARCHAR) │
  │ expires_at  (TIMESTAMP) │            │ provider_user_id(VARC) │
  │ revoked       (BOOLEAN) │            │ email         (VARCHAR) │
  └─────────────────────────┘            │ created_at  (TIMESTAMP) │
                                         │ updated_at  (TIMESTAMP) │
                                         └─────────────────────────┘
```

### 📋 `users` Table
Stores primary user accounts. Class mapping: `com.example.devify_backend.user.entity.User`.
*   `id`: Primary key, auto-incremented.
*   `email`: String, `unique = true`, `nullable = false`. Primary login parameter.
*   `password`: BCrypt hashed string. Can be empty for social-only users.
*   `role`: String (maps to enum `com.example.devify_backend.user.enums.Role`: `USER`, `ADMIN`).
*   `enabled`: Boolean (whether user is verified and allowed to login).
*   `email_verified`: Boolean.

### 📋 `sessions` Table
Tracks active user devices/refresh tokens. Class mapping: `com.example.devify_backend.session.entity.Session`.
*   `id`: Primary key.
*   `user_id`: Foreign key referencing `users(id)`, non-null.
*   `refresh_token`: UUID String, `unique = true`, `nullable = false`.
*   `ip_address`: String (captured client IP, supports `X-Forwarded-For`).
*   `user_agent`: String (client browser/device User-Agent string, length 512).
*   `device_type`: String (parsed device classification: `Mobile`, `Tablet`, `Desktop`, or `Unknown`).
*   `revoked`: Boolean (used to blacklist compromised or logged-out tokens).
*   `expires_at`: Timestamp.
*   *Indexes*: `idx_sessions_user_id` on `user_id`, `idx_sessions_expires_at` on `expires_at` (optimized for cleanup range scans).

### 📋 `oauth_identities` Table
Maps local accounts to federated login profiles. Class mapping: `com.example.devify_backend.auth.oauth2.entity.OAuthIdentity`.
*   `id`: Primary key.
*   `user_id`: Foreign key referencing `users(id)`, non-null.
*   `provider`: String representation of the enum `OAuthProvider` (`GOOGLE`, `GITHUB`).
*   `provider_user_id`: The provider's unique ID (Google `sub` or GitHub numeric `id` converted to String).
*   `email`: String (email returned from the provider).
*   *Unique Constraint*: `uq_provider_user_id` on composite columns `(provider, providerUserId)`.

---

## 2. Modular Package & Class Layout

Following Phase 8, the codebase is split into starter library classes and host consumer routes:

### 📦 Module 1: `devify-auth-starter` (Authentication Engine)
```
com.example.devify_backend
 ├── config                     (Auto-Configuration and Properties)
 │    ├── AppProperties.java    (Holds properties mapped to devify.* prefix)
 │    ├── DevifyAuthAutoConfiguration.java (Main library starter scan configurations)
 │    └── META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports (Registry)
 ├── logging                    (OpenTelemetry & Grafana Observability)
 │    ├── TraceFilter.java      (W3C traceparent / X-Request-ID filter into SLF4J MDC)
 │    └── AuthLogger.java       (SLF4J facade for domain audit events in Grafana logfmt)
 ├── auth                       (Direct auth controller routes)
 │    ├── controller
 │    │    └── AuthController.java (Direct auth endpoints: /register, /login, /refresh, /me, /change-password, /logout)
 │    ├── dto
 │    │    ├── ChangePasswordRequest.java (Validation for old and new password fields)
 │    │    └── ChangePasswordResponse.java (Result message and boolean flag)
 │    └── service
 │         └── AuthService.java (Audited auth service with token rotation and password changes)
 ├── security                   (Filters, Passwords, and OAuth callback handlers)
 │    ├── SecurityConfig.java   (Web Security chain, CorsConfigurationSource, PasswordEncoder, and dynamic public paths)
 │    ├── JwtAuthenticationFilter.java (Parses Authorization Bearer token header, binds MDC user)
 │    ├── JwtService.java       (Token signature parser and generator)
 │    ├── CustomUserDetailsService.java (Binds JPA repository users to security context)
 │    ├── ratelimit
 │    │    └── RateLimitFilter.java (Sliding window token bucket filter at Ordered.HIGHEST_PRECEDENCE + 1)
 │    └── oauth2/handler
 │         ├── OAuth2AuthenticationSuccessHandler.java (Drives Solution A transient cookies setup)
 │         └── OAuth2AuthenticationFailureHandler.java
 ├── cleanup                    (Automated Token Eviction & Lifecycle Maintenance)
 │    └── service
 │         └── TokenCleanupService.java (@Scheduled daily 3 AM cron bulk purge for expired tokens)
 ├── session                    (Database refresh sessions)
 ├── user                       (User models, controllers, and services)
 ├── verification               (Email registration tokens)
 └── passwordreset              (Password recovery tokens)
```

### 📦 Module 2: `devify-backend` (Consumer Web Application)
```
com.example.devify_backend
 ├── DevifyBackendApplication.java (Host runnable Spring Boot app class)
 └── consumer
      └── ConsumerController.java  (Defines public, protected, and admin role endpoints)
```

---

## 3. High-Priority Algorithms & Handlers

### 🔑 Authenticated Password Change & Invalidation Algorithm
Located in `AuthService.changePassword(String email, ChangePasswordRequest request)`:
1. **User Resolution**: Retrieves the authenticated user via email from the `UserRepository`.
2. **Current Password Verification**: Compares `request.getCurrentPassword()` with the stored hash using `passwordEncoder.matches(...)`. Throws `InvalidCredentialsException("Current password is incorrect")` if mismatched.
3. **Difference Check**: Validates that `request.getCurrentPassword()` is not identical to `request.getNewPassword()`. Throws `SamePasswordException` if equal.
4. **Hash & Persist**: Encodes `request.getNewPassword()` with BCrypt (`12` rounds default) and updates `user.setPassword(...)`.
5. **Multi-Device Session Invalidation**: Immediately invokes `sessionRepository.revokeAllByUserId(user.getId())` to force sign-out across all devices/refresh tokens.
6. **Audit Event**: Logs `PASSWORD_CHANGE_SUCCESS` via `AuthLogger`.

### 🌐 Out-of-the-Box CORS Configuration Algorithm
Configured via `CorsConfigurationSource` bean in `SecurityConfig.java`:
1. Collects default allowed frontend origins: `http://localhost:5173`, `http://localhost:3000`, `http://localhost:8080`, `http://localhost:8082`.
2. Ingests configured `appProperties.getFrontendUrl()` and `appProperties.getCors().getAllowedOrigins()`.
3. Normalizes and registers URL mapping on `/**`:
   - `allowedMethods`: `GET, POST, PUT, DELETE, PATCH, OPTIONS`.
   - `allowedHeaders`: `*` (including `Authorization`, `Content-Type`, `traceparent`, `X-Request-ID`).
   - `allowCredentials`: `true`.
   - `maxAge`: `3600L` (1 hour preflight cache).

### 🔑 OAuth Principal Extraction & Identity Resolution
In [OAuth2AuthenticationSuccessHandler.java](file:///d:/devify/main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/security/oauth2/handler/OAuth2AuthenticationSuccessHandler.java), we dynamically resolve profiles based on provider:
*   **Google**: Extracts OpenID Connect claims, fetching `sub` (String).
*   **GitHub**: Extracts standard OAuth2 claims, fetching `id` (integer) and converting it to String via `.toString()`.

### 🔑 Secure Transient Cookie Delivery (Solution A)
The successful authentication handler sets two short-lived, transient cookies before performing the redirection:

```java
private void writeTokenCookies(HttpServletRequest request, HttpServletResponse response, String accessToken, String refreshToken) {
    boolean isSecure = request.isSecure();
    
    // Create transient Access Token Cookie (Expires in 60s)
    Cookie accessCookie = new Cookie("access_token", accessToken);
    accessCookie.setHttpOnly(false); // Accessible to frontend scripts
    accessCookie.setSecure(isSecure);
    accessCookie.setPath("/");
    accessCookie.setMaxAge(60);
    accessCookie.setAttribute("SameSite", "Lax");
    response.addCookie(accessCookie);
    
    // Create transient Refresh Token Cookie (Expires in 60s)
    Cookie refreshCookie = new Cookie("refresh_token", refreshToken);
    refreshCookie.setHttpOnly(false);
    refreshCookie.setSecure(isSecure);
    refreshCookie.setPath("/");
    refreshCookie.setMaxAge(60);
    refreshCookie.setAttribute("SameSite", "Lax");
    response.addCookie(refreshCookie);
}
```

---

## 4. Exception Mapping Matrix

Exception handling is centralized in `GlobalExceptionHandler.java`. The following table defines how exceptions map to HTTP response statuses:

| Exception Class | Target HTTP Status | Response Message |
| :--- | :--- | :--- |
| `InvalidCredentialsException` | **401 Unauthorized** | Custom Exception Message |
| `SessionExpiredException` | **401 Unauthorized** | `"Session expired"` |
| `SessionRevokedException` | **401 Unauthorized** | `"Session revoked"` |
| `SessionNotFoundException` | **401 Unauthorized** | `"Session not found"` |
| `UserNotFoundException` | **404 Not Found** | `"User Not Found"` |
| `UserAlreadyExistsException` | **409 Conflict** | `"Email already registered"` |
| `EmailNotVerifiedException` | **403 Forbidden** | `"Please verify your email..."` |
| `SessionAccessDeniedException` | **403 Forbidden** | `"You cannot access this session"` |
| `AccessDeniedException` (Security) | **403 Forbidden** | `"Access denied"` |
| `MethodArgumentNotValidException` | **400 Bad Request** | Comma-separated list of field validation errors |
| `SamePasswordException` | **400 Bad Request** | `"New password must be different..."` |

---

## 5. Observability, Distributed Tracing & Logging Architecture

Devify implements a lightweight, zero-overhead observability stack designed for **Grafana Loki**, **Grafana Tempo**, and **OpenTelemetry**:

### 🔍 W3C Distributed Tracing (`TraceFilter`)
*   **Order**: `Ordered.HIGHEST_PRECEDENCE` (runs before Spring Security filter chain).
*   **W3C Header Support**: Ingests incoming `traceparent` (`00-<trace_id>-<span_id>-<flags>`) or `X-Request-ID`.
*   **Trace ID Generation**: When absent, generates a 128-bit hex UUID (32-char hex string) adhering to the OpenTelemetry trace specification.
*   **MDC Context**: Injects `traceId`, `spanId`, and `requestId` into SLF4J MDC.
*   **Response Headers**: Emits `X-Request-ID` and `traceparent` in every HTTP response.
*   **Thread Safety**: Guaranteed cleanup in `finally` block to prevent cross-request leakage in pooled servlet threads.

### 📜 Domain Logging Facade (`AuthLogger`)
Instead of scattered `log.info` calls with varied formats, all authentication audit events route through `AuthLogger.java`:
*   **Format**: Key-value `logfmt` format (`event=... user=... provider=... ip=...`), natively parsed and indexed into queryable labels by Grafana Loki.
*   **Audit Events**:
    *   `LOGIN_SUCCESS`: Records user email, auth provider (`LOCAL`, `GOOGLE`, `GITHUB`), and client IP.
    *   `LOGIN_FAILURE`: Records attempted email, sanitized failure reason, and client IP.
    *   `TOKEN_REFRESH`: Records refresh events with user context.
    *   `LOGOUT`: Records logout and session invalidation.
*   **MDC User Context**: `JwtAuthenticationFilter` enriches the MDC with `user=<email>` on successful token validation, so downstream controller and service logs automatically inherit the authenticated user context.

