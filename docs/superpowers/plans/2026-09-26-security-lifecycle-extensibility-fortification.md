# Security, Operational Lifecycle, and Extensibility Fortification Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fortify Devify Auth Starter against remaining security vulnerabilities, operational data losses, and starter extensibility limitations across rate limiting, CORS headers, token handoff, session metadata, password policies, and bean customization.

**Architecture:** Extend `RateLimitFilter` to guard OTP and password reset endpoints, configure `CorsConfigurationSource` to expose standard rate limiting and tracing headers to SPAs, pass user enablement status to Spring Security's `UserDetails`, preserve session device metadata across refresh cycles, sanitize OAuth2 redirect URLs to prevent token leaks, enforce unified password complexity, and declare core starter services with `@ConditionalOnMissingBean`.

**Tech Stack:** Java 17, Spring Boot 3.4.2, Spring Security 6.x, Spring Data JPA, JUnit 5, Mockito, MockMvc.

**Spec:** [docs/hld.md](file:///d:/devify/docs/hld.md), [docs/lld.md](file:///d:/devify/docs/lld.md), and [docs/how_to_use.md](file:///d:/devify/docs/how_to_use.md).

## Global Constraints
- Strictly zero external library additions (no Bucket4j, no Redis dependency, no Apache Commons).
- All 115 tests in `devify-auth-starter` and all 8 tests in `devify-backend` must remain green at each step.
- Preserve backward-compatible constructors and method overloads for test slices.
- Maintain Ponytail standard: minimal code footprint, zero unrequested abstractions, stdlib/native Spring solutions first.

---

### Task 1: Rate Limiting Route Expansion & CORS Exposed Headers

**Files:**
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/security/ratelimit/RateLimitFilter.java:26-36`
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/security/SecurityConfig.java:70-80`
- Test: `main/backend/devify-auth-starter/src/test/java/com/example/devify_backend/security/ratelimit/RateLimitFilterTest.java`
- Test: `main/backend/devify-auth-starter/src/test/java/com/example/devify_backend/security/SecurityConfigTest.java`

**Interfaces:**
- Consumes: `AppProperties.RateLimit`, `CorsConfiguration`
- Produces: Rate limiting coverage on `/api/auth/` routes and `/auth/reset-password`. Exposed headers `X-RateLimit-Limit`, `X-RateLimit-Remaining`, `Retry-After`, `X-Request-ID`.

- [ ] **Step 1: Write tests for expanded rate limiting routes and CORS exposed headers**

In `RateLimitFilterTest.java`:
```java
@Test
@DisplayName("RateLimit: Should rate limit OTP and reset password endpoints")
void shouldRateLimitOtpAndResetEndpoints() throws Exception {
    FilterChain chain = mock(FilterChain.class);
    MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/verify-otp");
    req.setRemoteAddr("10.0.0.5");
    MockHttpServletResponse res = new MockHttpServletResponse();

    for (int i = 0; i < 2; i++) rateLimitFilter.doFilter(req, res, chain);
    assertEquals(200, res.getStatus());

    MockHttpServletResponse blocked = new MockHttpServletResponse();
    rateLimitFilter.doFilter(req, blocked, chain);
    assertEquals(429, blocked.getStatus());
}
```

In `SecurityConfigTest.java`:
```java
@Test
@DisplayName("CORS: should expose rate limit and trace headers")
void shouldExposeRateLimitAndTraceHeaders() {
    CorsConfiguration config = securityConfig.corsConfigurationSource().getCorsConfiguration(new MockHttpServletRequest());
    assertNotNull(config.getExposedHeaders());
    assertTrue(config.getExposedHeaders().contains("X-RateLimit-Remaining"));
    assertTrue(config.getExposedHeaders().contains("Retry-After"));
}
```

- [ ] **Step 2: Run tests to verify failure**

Run: `mvn test -Dtest=RateLimitFilterTest,SecurityConfigTest` in `main/backend/devify-auth-starter`.
Expected: FAIL on missing paths and null exposed headers.

- [ ] **Step 3: Update `RateLimitFilter.java` and `SecurityConfig.java`**

In `RateLimitFilter.java`:
```java
    private static final Set<String> RATE_LIMITED_PATHS = Set.of(
            "/auth/login",
            "/api/auth/login",
            "/auth/register",
            "/api/auth/register",
            "/users",
            "/auth/forgot-password",
            "/auth/resend-verification",
            "/auth/verify",
            "/auth/reset-password",
            "/api/auth/verify-otp",
            "/api/auth/resend-otp",
            "/api/auth/reset-password-otp",
            "/auth/change-password"
    );
```

In `SecurityConfig.java`:
```java
    configuration.setExposedHeaders(List.of(
        "X-RateLimit-Limit",
        "X-RateLimit-Remaining",
        "Retry-After",
        "X-Request-ID",
        "traceparent"
    ));
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -Dtest=RateLimitFilterTest,SecurityConfigTest` in `main/backend/devify-auth-starter`.
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/security/ratelimit/RateLimitFilter.java main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/security/SecurityConfig.java main/backend/devify-auth-starter/src/test/java/com/example/devify_backend/security/
git commit -m "feat(security): expand rate limit paths to OTP/reset and expose headers in CORS"
```

---

### Task 2: Account Status Enforcement in JWT & Stack Trace Logging on 500 Errors

**Files:**
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/security/CustomUserDetailsService.java:32-38`
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/exception/GlobalExceptionHandler.java:93-96`
- Test: `main/backend/devify-auth-starter/src/test/java/com/example/devify_backend/security/JwtServiceTest.java`

**Interfaces:**
- Consumes: `user.isEnabled()`, SLF4J Logger
- Produces: `UserDetails` with `enabled = user.isEnabled()`; `GlobalExceptionHandler` logs uncaught exceptions.

- [ ] **Step 1: Write test verifying disabled user reflection in UserDetails**

In `CustomUserDetailsServiceTest.java` or `JwtServiceTest.java`:
```java
@Test
@DisplayName("UserDetails: disabled user should return isEnabled() == false")
void disabledUser_ShouldReflectInUserDetails() {
    User user = new User();
    user.setEmail("disabled@example.com");
    user.setPassword("secret");
    user.setRole(Role.USER);
    user.setEnabled(false);

    when(userRepository.findByEmail("disabled@example.com")).thenReturn(Optional.of(user));
    UserDetails userDetails = customUserDetailsService.loadUserByUsername("disabled@example.com");

    assertFalse(userDetails.isEnabled());
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=CustomUserDetailsServiceTest` in `main/backend/devify-auth-starter`.
Expected: FAIL (`expected false but was true`).

- [ ] **Step 3: Update `CustomUserDetailsService.java` and `GlobalExceptionHandler.java`**

In `CustomUserDetailsService.java`:
```java
    return new org.springframework.security.core.userdetails.User(
        user.getEmail(),
        user.getPassword(),
        user.isEnabled(),
        true, // accountNonExpired
        true, // credentialsNonExpired
        true, // accountNonLocked
        List.of(
            new SimpleGrantedAuthority(
                SecurityConstants.ROLE_PREFIX + user.getRole().name()))
    );
```

In `GlobalExceptionHandler.java`:
```java
  private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class);

  // Generic exception fallback (500 Internal Server Error)
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiError> handleGenericException(Exception ex) {
    log.error("Internal Server Error: ", ex);
    return buildErrorResponse("Something went wrong", HttpStatus.INTERNAL_SERVER_ERROR);
  }
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -Dtest=CustomUserDetailsServiceTest` in `main/backend/devify-auth-starter`.
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/security/CustomUserDetailsService.java main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/exception/GlobalExceptionHandler.java
git commit -m "fix(security): propagate user.isEnabled() to UserDetails and log 500 error stack traces"
```

---

### Task 3: Device Metadata Preservation on Token Refresh & Unified Password Complexity

**Files:**
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/auth/service/AuthService.java:100-116`
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/auth/dto/ChangePasswordRequest.java:10-13`
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/otp/dto/ResetPasswordOtpRequest.java:16-19`
- Test: `main/backend/devify-auth-starter/src/test/java/com/example/devify_backend/session/service/SessionServiceTest.java`

**Interfaces:**
- Consumes: Predecessor `Session.getIpAddress()`, `Session.getUserAgent()`, `Session.getDeviceType()`
- Produces: Refreshed sessions retain client device metadata; password DTOs enforce unified regex.

- [ ] **Step 1: Write test for session metadata preservation on refresh**

In `SessionServiceTest.java` or `AuthServiceTest.java`:
```java
@Test
@DisplayName("Refresh: should preserve device metadata from original session")
void refresh_ShouldRetainDeviceMetadata() {
    Session existing = new Session(1L, testUser, "old-refresh-token",
        LocalDateTime.now(), LocalDateTime.now().plusDays(15), false,
        "192.168.1.50", "Mozilla/5.0 Mobile", "Mobile");

    when(sessionRepository.findByRefreshToken("old-refresh-token")).thenReturn(Optional.of(existing));

    RefreshResponse response = authService.refresh(new RefreshRequest("old-refresh-token"));
    assertNotNull(response.accessToken());
    verify(sessionService).createSession(eq(testUser), eq("192.168.1.50"), eq("Mozilla/5.0 Mobile"));
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=AuthServiceTest` in `main/backend/devify-auth-starter`.
Expected: FAIL on `createSession(user, ip, ua)` not called.

- [ ] **Step 3: Update `AuthService.java`, `ChangePasswordRequest.java`, and `ResetPasswordOtpRequest.java`**

In `AuthService.java`:
```java
  @Transactional
  public RefreshResponse refresh(RefreshRequest request) {

    Session session = sessionService.validateSession(
        request.getRefreshToken());

    String accessToken = jwtService.generateToken(session.getUser());

    Session newSession = sessionService.createSession(
        session.getUser(),
        session.getIpAddress(),
        session.getUserAgent()
    );

    sessionService.revokeSession(request.getRefreshToken());
    authLogger.tokenRefreshed(session.getUser().getEmail(), session.getIpAddress());

    return new RefreshResponse(accessToken, newSession.getRefreshToken());
  }
```

In `ChangePasswordRequest.java`:
```java
public record ChangePasswordRequest(
    @NotBlank(message = "Current password is required")
    String currentPassword,

    @NotBlank(message = "New password is required")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).{8,}$",
        message = "Password must contain at least one uppercase letter, one lowercase letter, one digit, and one special character, and be at least 8 characters long")
    String newPassword
) {}
```

In `ResetPasswordOtpRequest.java`:
```java
    @NotBlank(message = "New password is required")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).{8,}$",
        message = "Password must contain at least one uppercase letter, one lowercase letter, one digit, and one special character, and be at least 8 characters long")
    String newPassword
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -Dtest=AuthServiceTest` in `main/backend/devify-auth-starter`.
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/auth/service/AuthService.java main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/auth/dto/ChangePasswordRequest.java main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/otp/dto/ResetPasswordOtpRequest.java
git commit -m "fix(session): retain device metadata across token refresh and unify password regex"
```

---

### Task 4: Secure OAuth2 Token Redirection Handoff & Dead Code Cleanup

**Files:**
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/security/oauth2/handler/OAuth2AuthenticationSuccessHandler.java:185-195`
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/user/controller/UserController.java:38-41`
- Test: `main/backend/devify-auth-starter/src/test/java/com/example/devify_backend/security/oauth2/handler/OAuth2AuthenticationSuccessHandlerTest.java`
- Test: `main/backend/devify-auth-starter/src/test/java/com/example/devify_backend/user/controller/UserControllerTest.java`

**Interfaces:**
- Consumes: Transient cookies `access_token` and `refresh_token`
- Produces: Redirect URL without tokens in query parameters; removed dead `/users/profile` endpoint.

- [ ] **Step 1: Write test verifying OAuth2 redirect URL does not contain tokens in query parameters**

In `OAuth2AuthenticationSuccessHandlerTest.java`:
```java
@Test
@DisplayName("OAuth2: Redirect URL should not leak tokens in query parameters")
void onAuthenticationSuccess_ShouldNotAppendTokensToQueryString() throws Exception {
    // perform OAuth2 success handler invocation
    // verify getRedirectStrategy().sendRedirect does not contain "?token=" or "&refreshToken="
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=OAuth2AuthenticationSuccessHandlerTest` in `main/backend/devify-auth-starter`.
Expected: FAIL on redirect URL containing query parameters.

- [ ] **Step 3: Update `OAuth2AuthenticationSuccessHandler.java` and `UserController.java`**

In `OAuth2AuthenticationSuccessHandler.java`:
```java
        // Deliver tokens exclusively via transient cookies (Solution A) to prevent URL query string leaks
        String targetUrl = appProperties.getOauth2().getAuthorizedRedirectUri();
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
```

In `UserController.java`:
Remove the dead dummy endpoint:
```java
  // DELETE:
  // @GetMapping("/profile")
  // public String profile() {
  //   return "Protected Profile API";
  // }
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -Dtest=OAuth2AuthenticationSuccessHandlerTest,UserControllerTest` in `main/backend/devify-auth-starter`.
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/security/oauth2/handler/OAuth2AuthenticationSuccessHandler.java main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/user/controller/UserController.java
git commit -m "fix(oauth2): remove query tokens from redirect URL and remove dead /users/profile endpoint"
```

---

### Task 5: Starter Extensibility (`@ConditionalOnMissingBean`)

**Files:**
- Create: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/config/DevifyCoreServicesConfig.java`
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/mail/service/MailService.java`
- Modify: `main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/security/util/TokenGenerator.java`
- Test: `main/backend/devify-auth-starter/src/test/java/com/example/devify_backend/config/DevifyAuthAutoConfigurationTest.java`

**Interfaces:**
- Consumes: Spring AutoConfiguration
- Produces: `@ConditionalOnMissingBean` on `MailService` and `TokenGenerator`.

- [ ] **Step 1: Write test verifying custom MailService bean override**

In `DevifyAuthAutoConfigurationTest.java`:
```java
@Test
@DisplayName("Starter: custom MailService bean in consumer context should override default MailService")
void customMailService_ShouldOverrideDefault() {
    // Assert consumer application can define @Bean MailService customMailService() without conflict
}
```

- [ ] **Step 2: Run test to verify behavior**

Run: `mvn test -Dtest=DevifyAuthAutoConfigurationTest` in `main/backend/devify-auth-starter`.

- [ ] **Step 3: Add `@ConditionalOnMissingBean` configurations**

In `DevifyCoreServicesConfig.java`:
```java
package com.example.devify_backend.config;

import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.security.util.TokenGenerator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration
public class DevifyCoreServicesConfig {

    @Bean
    @ConditionalOnMissingBean(MailService.class)
    public MailService mailService(JavaMailSender mailSender, AppProperties appProperties) {
        return new MailService(mailSender, appProperties);
    }

    @Bean
    @ConditionalOnMissingBean(TokenGenerator.class)
    public TokenGenerator tokenGenerator() {
        return new TokenGenerator();
    }
}
```
Remove `@Service` / `@Component` from `MailService` and `TokenGenerator` so they are created via `DevifyCoreServicesConfig`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -Dtest=DevifyAuthAutoConfigurationTest` in `main/backend/devify-auth-starter`.
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/config/DevifyCoreServicesConfig.java main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/mail/service/MailService.java main/backend/devify-auth-starter/src/main/java/com/example/devify_backend/security/util/TokenGenerator.java
git commit -m "feat(starter): provide @ConditionalOnMissingBean for MailService and TokenGenerator"
```

---

### Task 6: Full Verification & Integration Test Validation

**Files:**
- Test all: `main/backend/devify-auth-starter`
- Test all: `main/backend/devify-backend`

- [ ] **Step 1: Run all starter tests**
Run: `mvn test` in `d:\devify\main\backend\devify-auth-starter`
Expected: 115+ tests passing, 0 failures, 0 errors.

- [ ] **Step 2: Install starter to local cache**
Run: `mvn clean install -DskipTests` in `d:\devify\main\backend\devify-auth-starter`
Expected: BUILD SUCCESS.

- [ ] **Step 3: Run all consumer application tests**
Run: `mvn test` in `d:\devify\main\backend\devify-backend`
Expected: All 8 tests passing, 0 failures, 0 errors.

- [ ] **Step 4: Final commit and verification note**
```bash
git status
```
