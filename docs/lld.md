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
  ┌─────┴───────────────────┐                      │
  │        sessions         │                      │ *
  ├─────────────────────────┤            ┌─────────┴───────────────┐
  │ id          (BIGINT, PK)│            │     oauth_identities    │
  │ user_id    (BIGINT, FK) │            ├─────────────────────────┤
  │ refresh_token(VARCHAR,UQ)            │ id          (BIGINT, PK)│
  │ created_at  (TIMESTAMP) │            │ user_id    (BIGINT, FK) │
  │ expires_at  (TIMESTAMP) │            │ provider      (VARCHAR) │
  │ revoked       (BOOLEAN) │            │ provider_user_id(VARC) │
  └─────────────────────────┘            │ email         (VARCHAR) │
                                         │ created_at  (TIMESTAMP) │
                                         │ updated_at  (TIMESTAMP) │
                                         └─────────────────────────┘
```

### 📋 `users` Table
Stores primary user accounts. Created from [User.java](file:///d:/devify/main/backend/devify-backend/src/main/java/com/example/devify_backend/user/entity/User.java).
*   `id`: Primary key, auto-incremented.
*   `email`: String, `unique = true`, `nullable = false`. Primary login parameter.
*   `password`: BCrypt hashed string. Can be empty for social-only users.
*   `role`: String (maps to `com.example.devify_backend.user.enums.Role`: `USER`, `ADMIN`).
*   `enabled`: Boolean (whether user is verified and allowed to login).
*   `email_verified`: Boolean.

### 📋 `sessions` Table
Tracks active user devices/refresh tokens. Created from [Session.java](file:///d:/devify/main/backend/devify-backend/src/main/java/com/example/devify_backend/session/entity/Session.java).
*   `id`: Primary key.
*   `user_id`: Foreign key referencing `users(id)`, non-null.
*   `refresh_token`: UUID String, `unique = true`, `nullable = false`.
*   `revoked`: Boolean (used to blacklist compromised or logged-out tokens).
*   `expires_at`: Timestamp.
*   *Index*: `idx_sessions_user_id` on the `user_id` column.

### 📋 `oauth_identities` Table
Maps local accounts to federated login profiles. Created from [OAuthIdentity.java](file:///d:/devify/main/backend/devify-backend/src/main/java/com/example/devify_backend/auth/oauth2/entity/OAuthIdentity.java).
*   `id`: Primary key.
*   `user_id`: Foreign key referencing `users(id)`, non-null.
*   `provider`: String representation of the enum `AuthProvider` (e.g., `GOOGLE`).
*   `provider_user_id`: The provider's unique ID for the user (specifically the standard claim `sub` from the OIDC payload).
*   `email`: String (email returned from the provider).
*   *Unique Constraint*: `uq_provider_user_id` on composite columns `(provider, providerUserId)`.
*   *Index*: `idx_oauth_identities_user_id` on the `user_id` column.

---

## 2. Package & Class Layout

The codebase uses a domain-driven package organization:

```
com.example.devify_backend
 ├── config                     (Configuration classes)
 │    ├── AppProperties.java    (Centralized property configuration binder)
 │    ├── JwtConfiguration.java (Binds configuration properties)
 │    └── PasswordConfig.java   (BCrypt encoder registration)
 ├── auth                       (Core local & federated credential operations)
 │    ├── controller
 │    │    └── AuthController.java (Handles API routes /auth/*)
 │    ├── service
 │    │    └── AuthService.java    (Processes credentials and tokens)
 │    └── oauth2                (OAuth handlers and data objects)
 │         ├── entity
 │         │    ├── AuthProvider.java (Enum listing providers)
 │         │    └── OAuthIdentity.java (Association mapping model)
 │         └── repository
 │              └── OAuthIdentityRepository.java (Data query interface)
 ├── security                   (Authentication enforcement layer)
 │    ├── SecurityConfig.java   (Spring Security Filter Chain DSL config)
 │    ├── JwtAuthenticationFilter.java (Intercepts requests to parse Bearer tokens)
 │    ├── JwtService.java       (Decodes/Signs HS256 tokens)
 │    ├── CustomUserDetailsService.java (Translates DB users to Spring Security principals)
 │    └── oauth2
 │         └── handler
 │              ├── OAuth2AuthenticationSuccessHandler.java (Post-login router)
 │              └── OAuth2AuthenticationFailureHandler.java (Post-error router)
 ├── session                    (Refresh token sliding sessions)
 │    ├── entity
 │    │    └── Session.java
 │    ├── service
 │    │    └── SessionService.java
 │    └── repository
 │         └── SessionRepository.java
 ├── user                       (User accounts management)
 │    ├── entity
 │    │    └── User.java
 │    ├── service
 │    │    └── UserService.java
 │    └── repository
 │         └── UserRepository.java
 ├── verification               (Local registration email verification)
 └── passwordreset              (Local password change/recovery)
```

---

## 3. High-Priority Component Algorithms

### 🔑 JwtAuthenticationFilter: Process Pipeline
1.  **Intercept Request**: Evaluates the `Authorization` header.
    *   *Case 1*: Header is null or does not start with `Bearer `. Passes the request down the filter chain and returns.
    *   *Case 2*: Parses token string after `Bearer `.
2.  **Decrypt Claims**: Calls `jwtService.extractEmail(token)`.
    *   If signature verification fails (keys mismatch or token expired), logs warnings, halts processing, and passes down the filter chain.
3.  **Evaluate Context**: If the email is extracted successfully and the `SecurityContextHolder` is not authenticated:
    *   Loads database user details using `CustomUserDetailsService`.
    *   Checks `jwtService.isTokenValid(token, userDetails)`.
    *   If valid, builds a `UsernamePasswordAuthenticationToken` using user authorities and sets it in the Security Context.
4.  **Forward Request**: Continues filter execution.

### 🔑 Account-Linking Policy (Success Handler)
Algorithm execution inside [OAuth2AuthenticationSuccessHandler.java](file:///d:/devify/main/backend/devify-backend/src/main/java/com/example/devify_backend/security/oauth2/handler/OAuth2AuthenticationSuccessHandler.java):

```java
// Extract Profile claims
String email = oAuth2User.getAttribute("email");
String sub = oAuth2User.getAttribute("sub");

// 1. Query OAuthIdentity
OAuthIdentity identity = oAuthIdentityRepository.findByProviderAndSub(GOOGLE, sub);

if (identity != null) {
    // Returning social user: login directly
    User user = identity.getUser();
    issueTokensAndRedirect(user);
} else {
    // 2. Query core User table by email
    User user = userRepository.findByEmail(email);
    
    if (user != null) {
        // Local user account exists
        if (user.isEmailVerified() && user.isEnabled()) {
            // Safe to merge: link Google and login
            OAuthIdentity newIdentity = createIdentity(user, GOOGLE, sub);
            issueTokensAndRedirect(user);
        } else {
            // Unverified local user: block potential account takeover
            redirectToFrontendLoginWithError("Account linking not allowed for unverified local users.");
        }
    } else {
        // 3. New User: Provision account & link provider
        User newUser = createNewUser(email, name, enabled=true, verified=true);
        OAuthIdentity newIdentity = createIdentity(newUser, GOOGLE, sub);
        issueTokensAndRedirect(newUser);
    }
}
```

---

## 4. Exception Mapping Matrix

Exception handling is centralized in [GlobalExceptionHandler.java](file:///d:/devify/main/backend/devify-backend/src/main/java/com/example/devify_backend/exception/GlobalExceptionHandler.java). The following table defines how exceptions map to HTTP response statuses:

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
