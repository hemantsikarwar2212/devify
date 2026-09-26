# 📐 High-Level Design (HLD) — Devify Authentication System

This document outlines the high-level system architecture, patterns, and component structures of the Devify authentication engine.

---

## 1. System Context & Overview

Devify is a secure, reusable authentication infrastructure built using **Java 17**, **Spring Boot 3.4.2**, and **Spring Security 6.x**. It integrates two primary identity paradigms into a single token execution system:

1.  **Direct Credentials Authentication**: Username/password registration, email verification, and password recovery.
2.  **Federated Identity (OAuth2/OIDC)**: Delegated login handshake via Google OIDC and GitHub OAuth2.

### 🧱 Modular Architecture (Phase 8 Starter)
Devify is designed as a reusable starter package, consisting of two modules:
*   `devify-auth-starter`: A library dependency encapsulating all database models, security filters, session managers, and controller routes. It uses Spring Boot auto-configuration (`DevifyAuthAutoConfiguration`) to boot up seamlessly in any host application.
*   `devify-backend`: A sample consumer application that imports `devify-auth-starter` as a dependency, configures properties under the `devify.*` namespace, and implements custom business routes.

```mermaid
graph TD
    Client[Web / Mobile Client] -->|HTTP Requests| TraceFilter[TraceFilter: W3C traceparent / X-Request-ID]
    TraceFilter -->|Pre-Auth Security| RateLimit[RateLimitFilter: In-Memory Sliding Window]
    RateLimit -->|Within Limit| SecurityFilterChain[Spring Security 6 Filter Chain]
    RateLimit -->|Exceeded Limit| TooManyRequests[HTTP 429 Too Many Requests]
    SecurityFilterChain -->|PermitAll Auth Endpoints| AuthController[AuthController]
    SecurityFilterChain -->|Bearer JWT Header| JwtFilter[JwtAuthenticationFilter]
    SecurityFilterChain -->|OAuth Authorization Requests| OAuthFilters[OAuth2 Login Filters]
    
    subgraph devify-auth-starter [Starter Library Module]
        AuthController -->|Direct Login/Refresh| AuthService[AuthService]
        JwtFilter -->|Extract & Validate Subject| JwtService[JwtService]
        OAuthFilters -->|OIDC Redirection Handshake| Google[Google Identity Provider]
        OAuthFilters -->|OAuth Redirection Handshake| GitHub[GitHub Identity Provider]
        OAuthFilters -->|Success Callback| SuccessHandler[OAuth2AuthenticationSuccessHandler]
        SuccessHandler -->|Issue Tokens & Link| SessionService[SessionService]
        TokenCleanup[TokenCleanupService: Daily 3:00 AM Cron] -.->|Purge Expired| DB[(PostgreSQL / MySQL DB)]
    end

    subgraph devify-backend [Consumer Application Module]
        ConsumerController[ConsumerController]
    end
    
    SecurityFilterChain -->|PermitAll Public Paths| ConsumerController
```

---

## 2. Core Architectural Patterns

### 🔒 Stateless Session-Backed JWT Architecture
Devify utilizes a **hybrid token-session** approach:
*   **Authentication**: Clients authenticate API requests using standard JSON Web Tokens (JWT) passed in the `Authorization: Bearer <Token>` header. This operation is entirely stateless; the server parses the signature key without querying database records.
*   **Sliding Session Lifecycle**: Refresh token rotation is database-backed. A `Session` entity tracks active devices, expiration limits, and revocation states. When refreshing, the old refresh token is blacklisted, and a new refresh token/access token pair is issued.
*   **Revocation**: Single-device logout, remote device logouts, and password change events invalidate specific or all active session keys in the database immediately.

### 🌐 Federated OAuth2/OIDC Redirection
Redirection authorization is delegated to Spring Security's native OAuth2 client stack:
*   Clients initiate authentication at `/oauth2/authorization/google` or `/oauth2/authorization/github`.
*   Spring Security validates authorization signatures. Once authorized, control is handed off to our custom handler to provision the database user, link accounts, and deliver the session tokens.

### 🍪 Secure Token Handoff (Solution A)
To prevent token leakage in browser history, server logs, or `Referer` headers during social redirects, Devify delivers tokens via secure transient cookies:
1.  On successful social authentication, the success handler sets short-lived (60s), non-JavaScript-readable (`httpOnly=false`, for frontend extraction), secure transit cookies (`access_token`, `refresh_token`).
2.  The handler redirects the user to `/oauth2/redirect`.
3.  The client extracts the tokens from the transient cookies, saves them to secure storage (e.g. local memory, secure cookie), and deletes/discards the transient cookies.

### 📊 OpenTelemetry & Grafana Observability Pipeline
Devify implements zero-dependency distributed tracing and audit logging:
*   **W3C Distributed Tracing**: `TraceFilter` intercepts every incoming HTTP request at `Ordered.HIGHEST_PRECEDENCE`. It reads standard W3C `traceparent` or `X-Request-ID` headers (or creates a 128-bit hex UUID), populating SLF4J MDC with `traceId` and `spanId`.
*   **MDC User Context Enrichment**: `JwtAuthenticationFilter` enriches MDC with `user=<email>` upon validating incoming JWTs, allowing all application and security logs in the request thread to be correlated by user and trace.
*   **SLF4J Audit Facade (`AuthLogger`)**: Emits structured security events (`LOGIN_SUCCESS`, `LOGIN_FAILURE`, `TOKEN_REFRESH`, `LOGOUT`) in `logfmt` format, natively queryable and indexable by Grafana Loki and linkable to Grafana Tempo traces.

### 🛡️ Sliding-Window Rate Limiting Engine
Devify intercepts incoming requests with `RateLimitFilter` at `@Order(Ordered.HIGHEST_PRECEDENCE + 1)`:
*   **Per-IP Token Bucket**: Utilizes a high-performance in-memory `ConcurrentHashMap` with periodic stale window pruning to track request counters per IP address.
*   **Reverse Proxy Aware**: Evaluates `X-Forwarded-For` header IPs to ensure accurate rate limiting behind CDNs or load balancers.
*   **Standards-Compliant Response**: Provides `X-RateLimit-Limit`, `X-RateLimit-Remaining`, and `Retry-After` headers, returning HTTP 429 when limits are breached.

### 🧹 Automated Database Cleanup & Token Eviction
Devify schedules proactive maintenance via `TokenCleanupService`:
*   **Daily Cron Purge**: Executes at 3:00 AM daily (`0 0 3 * * ?`) using Spring's `@Scheduled` infrastructure.
*   **Bulk Atomic Deletes**: Issues direct `@Modifying` queries against `sessions`, `email_verification_tokens`, and `password_reset_tokens` for records where `expires_at < NOW()`.
*   **Index-Optimized**: Relies on dedicated B-Tree indexes (`idx_*_expires_at`) to ensure sub-millisecond range deletes without database table locking.

### 🌐 Out-of-the-Box CORS Architecture
Devify ships with zero-configuration CORS support built directly into `SecurityConfig`:
*   Allows cross-origin requests from standard frontend development ports (`5173`, `3000`, `8080`, `8082`) and `devify.frontend-url`.
*   Supports cookies and credentials (`allowCredentials=true`).
*   Preconfigures all standard HTTP methods (`GET, POST, PUT, DELETE, PATCH, OPTIONS`) and headers (`Authorization, Content-Type, traceparent, X-Request-ID`).
*   Permits instant override via `devify.cors.*` properties or environment variables (`DEVIFY_CORS_ALLOWED_ORIGINS`).

---

## 3. Core Request Flows

### 📋 Flow 1: Local Email/Password Login
```mermaid
sequenceDiagram
    autonumber
    actor Browser as Client Browser
    participant API as AuthController
    participant Service as AuthService
    participant DB as PostgreSQL DB
    
    Browser->>API: POST /auth/login (email, password)
    API->>Service: login(request)
    Service->>DB: Query User by Email
    DB-->>Service: Return User Entity
    Note over Service: Match passwords (BCrypt)<br/>Verify user.isEnabled() == true
    Service->>Service: Generate JWT (JwtService)
    Service->>DB: Save Session (SessionService)
    DB-->>Service: Return Session
    Service-->>API: Return LoginResponse (Access JWT, Refresh UUID)
    API-->>Browser: HTTP 200 (JSON Payload)
```

### 📋 Flow 2: Social OAuth2 Authentication & Transient Handoff
```mermaid
sequenceDiagram
    autonumber
    actor Browser as Client Browser
    participant App as Devify Starter
    participant Sec as Spring Security 6
    participant Provider as Google / GitHub
    participant DB as PostgreSQL DB
    
    Browser->>App: GET /oauth2/authorization/{provider}
    App-->>Browser: Redirect to Social Consent Page
    Browser->>Provider: Authenticate & Consent
    Provider-->>Browser: Redirect to Callback (Auth Code)
    Browser->>Sec: GET /login/oauth2/code/{provider}?code=...
    Sec->>Provider: Exchange Code for Access & ID Tokens
    Provider-->>Sec: Return Profile Claims (sub/id, email)
    Sec->>App: Invoke OAuth2AuthenticationSuccessHandler
    
    Note over App: Resolve Provider claims (Google sub vs GitHub id)
    App->>DB: Query OAuthIdentity by provider & sub
    
    alt Identity Exists (Returning Social User)
        DB-->>App: Return linked User
    else Identity Does Not Exist
        App->>DB: Query User by Email
        alt Local User Exists & Verified (Merge Account)
            DB-->>App: Return User
            App->>DB: Save new OAuthIdentity (linked)
        else Local User Exists & Unverified (Block Takeover)
            App-->>Browser: 302 Redirect to /login?error=Linking+Blocked
        else Local User Does Not Exist (Provision New)
            App->>DB: Save new User (enabled=true, verified=true)
            App->>DB: Save new OAuthIdentity (linked)
        end
    end
    
    App->>App: Generate Access JWT & Refresh Token
    App->>DB: Save Session (SessionService)
    Note over App: Set access_token and refresh_token transient cookies
    App-->>Browser: 302 Redirect to Frontend URL + /oauth2/redirect (No tokens in query!)
```

### 📋 Flow 3: Current User Profile Retrieval (`GET /auth/me`)
```mermaid
sequenceDiagram
    autonumber
    actor Browser as Client Browser
    participant Filter as JwtAuthenticationFilter
    participant API as AuthController
    participant Service as AuthService
    participant DB as PostgreSQL DB
    
    Browser->>Filter: GET /auth/me (Header: Authorization: Bearer <AccessJWT>)
    Filter->>Filter: Parse & Validate JWT signature (JwtService)
    Filter->>Filter: Populate SecurityContext with user email
    Filter->>API: Forward authenticated request
    API->>Service: getCurrentUser(authenticatedEmail)
    Service->>DB: Query User by Email
    DB-->>Service: Return User Entity
    Service-->>API: Map to UserResponse (id, name, email, role, emailVerified)
    API-->>Browser: HTTP 200 OK (JSON User Profile)
```

### 📋 Flow 4: Token Refresh Rotation (Sliding Window)
```mermaid
sequenceDiagram
    autonumber
    actor Browser as Client Browser
    participant API as AuthController
    participant Service as AuthService
    participant DB as PostgreSQL DB
    
    Browser->>API: POST /auth/refresh (refreshToken)
    API->>Service: refresh(request)
    Service->>DB: Query & Validate Session (not expired, not revoked)
    DB-->>Service: Return Session
    Service->>DB: Revoke Old Session (revoked=true)
    Service->>Service: Generate new Access JWT
    Service->>DB: Save New Session (updated refresh UUID)
    DB-->>Service: Return New Session
    Service-->>API: Return RefreshResponse (Access JWT, Refresh UUID)
    API-->>Browser: HTTP 200 (JSON Payload)
```

### 📋 Flow 5: Authenticated Password Change & Multi-Device Session Revocation
```mermaid
sequenceDiagram
    autonumber
    actor Browser as Client Browser
    participant Filter as JwtAuthenticationFilter
    participant API as AuthController
    participant Service as AuthService
    participant DB as PostgreSQL DB
    
    Browser->>Filter: POST /auth/change-password (Header: Bearer <Token>, {currentPassword, newPassword})
    Filter->>Filter: Validate JWT and establish SecurityContext
    Filter->>API: Forward to AuthController
    API->>Service: changePassword(authenticatedEmail, request)
    Service->>DB: Query User by Email
    DB-->>Service: Return User
    Note over Service: Validate currentPassword with BCrypt<br/>Ensure newPassword != currentPassword
    Service->>Service: BCrypt encode newPassword
    Service->>DB: Save updated password hash to users table
    Service->>DB: Revoke all active sessions (sessionRepository.revokeAllByUserId)
    Service-->>API: Return ChangePasswordResponse (success=true)
    API-->>Browser: HTTP 200 OK (Please log in with new password)
```

---

## 4. Architectural Scorecard

*   **Authentication Modularity**: **High**. Reusable Spring Boot auto-configuration permits immediate drop-in integration without code copying.
*   **Secure by Default**: **High**. Host application routes default to protected unless explicitly added to `devify.security.public-paths`.
*   **Credential Handoff Security**: **High**. Using short-lived transient cookies eliminates URL credential exposure risks.
*   **Out-of-the-Box Frontend Readiness**: **High**. Preconfigured CORS, `/auth/me` user profile discovery, and unified `/auth/register` endpoints.
