# 📐 High-Level Design (HLD) — Devify Authentication System

This document outlines the high-level system architecture, patterns, and component structures of the Devify authentication engine.

---

## 1. System Context & Overview

Devify is a secure Web API backend built using **Java 17**, **Spring Boot 3.4.2**, and **Spring Security 6.x**. It integrates two primary identity paradigms into a single token execution system:

1.  **Direct Credentials Authentication**: Username/password registration, email verification, and password recovery.
2.  **Federated Identity (OAuth2/OIDC)**: Delegated login handshake via Google OIDC.

```mermaid
graph TD
    Client[Web / Mobile Client] -->|HTTPS Requests| SecurityFilterChain[Spring Security 6 Filter Chain]
    SecurityFilterChain -->|PermitAll Auth Endpoints| AuthController[AuthController]
    SecurityFilterChain -->|Bearer JWT Header| JwtFilter[JwtAuthenticationFilter]
    SecurityFilterChain -->|OAuth Authorization Requests| OAuthFilters[OAuth2 Login Filters]
    
    AuthController -->|Direct Login/Refresh| AuthService[AuthService]
    JwtFilter -->|Extract & Validate Subject| UserController[UserController]
    OAuthFilters -->|OIDC Redirection Handshake| Google[Google Identity Provider]
    OAuthFilters -->|Success Callback| SuccessHandler[OAuth2AuthenticationSuccessHandler]
    
    AuthService -->|Generate Tokens| JwtService[JwtService]
    AuthService -->|Manage Sessions| SessionService[SessionService]
    SuccessHandler -->|Issue Tokens & Link| SessionService
```

---

## 2. Core Architectural Patterns

### 🔒 Stateless Session-Backed JWT Architecture
Devify utilizes a **hybrid token-session** approach:
*   **Authentication**: Clients authenticate API requests using standard JSON Web Tokens (JWT) passed in the `Authorization: Bearer <Token>` header. This operation is entirely stateless; the server parses the signature key without querying database records.
*   **Sliding Session Lifecycle**: Refresh token rotation is database-backed. A `Session` entity tracks active devices, expiration limits, and revocation states. When refreshing, the old refresh token is blacklisted, and a new refresh token/access token pair is issued.
*   **Revocation**: Single-device logout, remote device logouts, and password change events invalidate specific or all active session keys in the database immediately.

### 🌐 Federated OIDC Redirection
Redirection authorization is delegated to Spring Security's native OAuth2 client stack:
*   Clients initiate authentication at `/oauth2/authorization/google`.
*    Spring Security validates OIDC authorization signatures against Google's public JWK keys.
*   Once authorized, control is handed off to our custom handler to provision the database user, enforce anti-hijack policies, and issue Devify access/refresh tokens.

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

### 📋 Flow 2: Google OIDC Authentication & Account-Linking
This flow describes the execution paths for first-time social users, returning social users, and verified/unverified local user merging:

```mermaid
sequenceDiagram
    autonumber
    actor Browser as Client Browser
    participant App as Devify Backend
    participant Sec as Spring Security 6
    participant Google as Google Identity
    participant DB as PostgreSQL DB
    
    Browser->>App: GET /oauth2/authorization/google
    App-->>Browser: Redirect to Google Consent Page
    Browser->>Google: Authenticate & Consent
    Google-->>Browser: Redirect to Callback (Auth Code)
    Browser->>Sec: GET /login/oauth2/code/google?code=...
    Sec->>Google: Exchange Code for Access & ID Tokens
    Google-->>Sec: Return OIDC ID Token & Profile
    Sec->>App: Invoke OAuth2AuthenticationSuccessHandler
    
    Note over App: Extract sub (Provider ID) & email
    App->>DB: Query OAuthIdentity by sub
    
    alt Identity Exists (Returning Google User)
        DB-->>App: Return linked User
    else Identity Does Not Exist
        App->>DB: Query User by Email
        alt Local User Exists & Verified (Merge Account)
            DB-->>App: Return User
            App->>DB: Save new OAuthIdentity (Google linked)
        else Local User Exists & Unverified (Block Takeover)
            App-->>Browser: 302 Redirect to /login?error=Linking+Blocked
        else Local User Does Not Exist (Provision New)
            App->>DB: Save new User (enabled=true, verified=true)
            App->>DB: Save new OAuthIdentity (Google linked)
        end
    end
    
    App->>App: Generate Access JWT (JwtService)
    App->>DB: Save Session (SessionService)
    App-->>Browser: 302 Redirect to Frontend URL + ?token=JWT&refresh_token=UUID
```

### 📋 Flow 3: Token Refresh Rotation (Sliding Window)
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

---

## 4. Architectural Scorecard

*   **Authentication Modularity**: **High**. Separation of direct credential filters and social redirects ensures that disabling one does not disrupt the other.
*   **Database Isolation**: **High**. Storing credential mappings in [OAuthIdentity.java](file:///d:/devify/main/backend/devify-backend/src/main/java/com/example/devify_backend/auth/oauth2/entity/OAuthIdentity.java) keeps the core user table schema independent of external API fields.
*   **Production Readiness**: **Ready**. All sensitive tokens and credentials are mapped to environment configurations.
