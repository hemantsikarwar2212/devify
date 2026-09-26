package com.example.devify_backend.security;

import com.example.devify_backend.auth.controller.AuthController;
import com.example.devify_backend.auth.service.AuthService;
import com.example.devify_backend.common.controller.HealthController;
import com.example.devify_backend.passwordreset.controller.PasswordResetController;
import com.example.devify_backend.passwordreset.service.PasswordResetService;
import com.example.devify_backend.user.controller.UserController;
import com.example.devify_backend.user.service.UserService;
import com.example.devify_backend.verification.service.VerificationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        AuthController.class,
        UserController.class,
        PasswordResetController.class,
        HealthController.class
})
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private PasswordResetService passwordResetService;

    @MockitoBean
    private VerificationService verificationService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private com.example.devify_backend.security.oauth2.handler.OAuth2AuthenticationSuccessHandler oauth2SuccessHandler;

    @MockitoBean
    private com.example.devify_backend.security.oauth2.handler.OAuth2AuthenticationFailureHandler oauth2FailureHandler;

    // =========================================================================
    // Public Endpoints (PermitAll)
    // =========================================================================

    @Test
    @DisplayName("Security: GET /health should be public")
    void health_ShouldBePublic() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Security: POST /users (registration) should be public")
    void createUser_ShouldBePublic() throws Exception {
        mockMvc.perform(post("/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"email\":\"test@example.com\",\"password\":\"ValidPass123!\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Security: POST /auth/login should be public")
    void login_ShouldBePublic() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@example.com\",\"password\":\"ValidPass123!\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Security: POST /auth/forgot-password should be public")
    void forgotPassword_ShouldBePublic() throws Exception {
        mockMvc.perform(post("/auth/forgot-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@example.com\"}"))
                .andExpect(status().isOk());
    }

    // =========================================================================
    // Protected Endpoints (Authentication Required)
    // =========================================================================

    @Test
    @DisplayName("Security: GET /users/profile should return 401 Unauthorized without token")
    void profile_WithoutAuth_ShouldReturn401() throws Exception {
        mockMvc.perform(get("/users/profile"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Security: GET /auth/sessions should return 401 Unauthorized without token")
    void sessions_WithoutAuth_ShouldReturn401() throws Exception {
        mockMvc.perform(get("/auth/sessions"))
                .andExpect(status().isUnauthorized());
    }

    // =========================================================================
    // Admin Role Protection (RBAC)
    // =========================================================================

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("Security: GET /users/admin should return 403 Forbidden for USER role")
    void adminEndpoint_WithUserRole_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/users/admin"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Security: GET /users/admin should return 200 OK for ADMIN role")
    void adminEndpoint_WithAdminRole_ShouldReturn200() throws Exception {
        mockMvc.perform(get("/users/admin"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("Security: PUT /users/{id}/role should return 403 Forbidden for USER role")
    void updateRole_WithUserRole_ShouldReturn403() throws Exception {
        mockMvc.perform(put("/users/1/role")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    @Autowired
    private SecurityConfig securityConfig;

    @Test
    @DisplayName("CORS: should expose rate limit and trace headers")
    void shouldExposeRateLimitAndTraceHeaders() {
        org.springframework.web.cors.CorsConfiguration config = securityConfig.corsConfigurationSource().getCorsConfiguration(new org.springframework.mock.web.MockHttpServletRequest());
        assertNotNull(config);
        assertNotNull(config.getExposedHeaders());
        assertTrue(config.getExposedHeaders().contains("X-RateLimit-Remaining"));
        assertTrue(config.getExposedHeaders().contains("Retry-After"));
        assertTrue(config.getExposedHeaders().contains("X-Request-ID"));
    }
}
