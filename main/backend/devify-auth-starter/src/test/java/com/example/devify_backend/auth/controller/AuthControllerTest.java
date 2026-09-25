package com.example.devify_backend.auth.controller;

import com.example.devify_backend.auth.dto.LoginRequest;
import com.example.devify_backend.auth.dto.LoginResponse;
import com.example.devify_backend.auth.dto.LogoutDeviceRequest;
import com.example.devify_backend.auth.dto.LogoutRequest;
import com.example.devify_backend.auth.dto.LogoutResponse;
import com.example.devify_backend.auth.dto.RefreshRequest;
import com.example.devify_backend.auth.dto.RefreshResponse;
import com.example.devify_backend.auth.service.AuthService;
import com.example.devify_backend.security.CustomUserDetailsService;
import com.example.devify_backend.security.JwtAuthenticationEntryPoint;
import com.example.devify_backend.security.JwtService;
import com.example.devify_backend.session.dto.SessionResponse;
import com.example.devify_backend.verification.dto.ResendVerificationRequest;
import com.example.devify_backend.verification.dto.ResendVerificationResponse;
import com.example.devify_backend.verification.service.VerificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.devify_backend.security.SecurityConfig;
import org.springframework.context.annotation.Import;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import com.example.devify_backend.security.JwtAuthenticationEntryPoint;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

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

    @MockitoBean
    private com.example.devify_backend.user.service.UserService userService;

    // =========================================================================
    // POST /auth/login
    // =========================================================================

    @Test
    @DisplayName("POST /auth/login: Should return 200 OK and tokens when request is valid")
    void login_WhenRequestIsValid_ShouldReturn200AndTokens() throws Exception {
        LoginRequest request = new LoginRequest();
        request.email = "user@example.com";
        request.password = "password123";

        LoginResponse loginResponse = new LoginResponse("access-token-123", "refresh-token-123");
        when(authService.login(any(LoginRequest.class), any())).thenReturn(loginResponse);

        mockMvc.perform(post("/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token-123"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-token-123"));

        verify(authService, times(1)).login(any(LoginRequest.class), any());
    }

    @Test
    @DisplayName("POST /auth/login: Should return 400 Bad Request when validation fails")
    void login_WhenRequestIsInvalid_ShouldReturn400BadRequest() throws Exception {
        LoginRequest request = new LoginRequest();
        request.email = "invalid-email";
        request.password = "";

        mockMvc.perform(post("/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(authService, never()).login(any());
    }

    // =========================================================================
    // POST /auth/refresh
    // =========================================================================

    @Test
    @DisplayName("POST /auth/refresh: Should return 200 OK and rotated tokens when request is valid")
    void refresh_WhenRequestIsValid_ShouldReturn200AndRotatedTokens() throws Exception {
        RefreshRequest request = new RefreshRequest();
        request.setRefreshToken("old-refresh-token");

        RefreshResponse response = new RefreshResponse("new-access-token", "new-refresh-token");
        when(authService.refresh(any(RefreshRequest.class))).thenReturn(response);

        mockMvc.perform(post("/auth/refresh")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-access-token"))
                .andExpect(jsonPath("$.refreshToken").value("new-refresh-token"));
    }

    // =========================================================================
    // POST /auth/logout
    // =========================================================================

    @Test
    @DisplayName("POST /auth/logout: Should return 200 OK when logout is successful")
    void logout_WhenRequestIsValid_ShouldReturn200OK() throws Exception {
        LogoutRequest request = new LogoutRequest();
        request.setRefreshToken("refresh-token-to-revoke");

        when(authService.logout(any(LogoutRequest.class))).thenReturn(new LogoutResponse("Logged out successfully"));

        mockMvc.perform(post("/auth/logout")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully"));
    }

    // =========================================================================
    // GET /auth/sessions
    // =========================================================================

    @Test
    @WithMockUser(username = "user@example.com")
    @DisplayName("GET /auth/sessions: Should return 200 OK and list of active user sessions")
    void getMySessions_WhenAuthenticated_ShouldReturnSessionsList() throws Exception {
        SessionResponse session = new SessionResponse(1L, "2026-07-21T10:00:00", "2026-07-21T11:00:00", false);
        when(authService.getMySessions("user@example.com")).thenReturn(List.of(session));

        mockMvc.perform(get("/auth/sessions").with(user("user@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].createdAt").value("2026-07-21T10:00:00"))
                .andExpect(jsonPath("$[0].revoked").value(false));
    }

    // =========================================================================
    // POST /auth/logout-device
    // =========================================================================

    @Test
    @WithMockUser(username = "user@example.com")
    @DisplayName("POST /auth/logout-device: Should return 200 OK when device session is logged out")
    void logoutSession_WhenAuthenticatedAndValidSessionId_ShouldReturn200OK() throws Exception {
        LogoutDeviceRequest request = new LogoutDeviceRequest();
        request.setSessionId(10L);

        when(authService.logoutDevice(eq(10L), eq("user@example.com")))
                .thenReturn(new LogoutResponse("Session logged out successfully"));

        mockMvc.perform(post("/auth/logout-device")
                        .with(csrf())
                        .with(user("user@example.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Session logged out successfully"));
    }

    // =========================================================================
    // POST /auth/logout-all
    // =========================================================================

    @Test
    @WithMockUser(username = "user@example.com")
    @DisplayName("POST /auth/logout-all: Should return 200 OK when all devices are logged out")
    void logoutAll_WhenAuthenticated_ShouldReturn200OK() throws Exception {
        when(authService.logoutAllDevices("user@example.com"))
                .thenReturn(new LogoutResponse("Logged out from all devices"));

        mockMvc.perform(post("/auth/logout-all").with(csrf()).with(user("user@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out from all devices"));
    }

    // =========================================================================
    // GET /auth/verify
    // =========================================================================

    @Test
    @DisplayName("GET /auth/verify: Should return 200 OK when token is verified")
    void verifyEmail_WhenTokenProvided_ShouldReturn200OK() throws Exception {
        doNothing().when(verificationService).verifyEmailToken("valid-token");

        mockMvc.perform(get("/auth/verify").param("token", "valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Email verified successfully"))
                .andExpect(jsonPath("$.success").value(true));

        verify(verificationService, times(1)).verifyEmailToken("valid-token");
    }

    // =========================================================================
    // POST /auth/resend-verification
    // =========================================================================

    @Test
    @DisplayName("POST /auth/resend-verification: Should return 200 OK when resend request is valid")
    void resendVerification_WhenValidEmail_ShouldReturn200OK() throws Exception {
        ResendVerificationRequest request = new ResendVerificationRequest("user@example.com");
        ResendVerificationResponse response = new ResendVerificationResponse("Verification email sent");

        when(verificationService.resendVerificationEmail(any(ResendVerificationRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/auth/resend-verification")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Verification email sent"));
    }

    // =========================================================================
    // POST /auth/register
    // =========================================================================

    @Test
    @DisplayName("POST /auth/register: Should register user and return 201 Created")
    void register_WhenValidRequest_ShouldReturn201Created() throws Exception {
        com.example.devify_backend.user.dto.CreateUserRequest request = new com.example.devify_backend.user.dto.CreateUserRequest();
        request.name = "Jane Doe";
        request.email = "jane@example.com";
        request.password = "Password123!";

        com.example.devify_backend.user.dto.UserResponse response = new com.example.devify_backend.user.dto.UserResponse(
            1L, "Jane Doe", "jane@example.com", com.example.devify_backend.user.enums.Role.USER, false, false
        );

        when(userService.createUser(any())).thenReturn(response);

        mockMvc.perform(post("/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("jane@example.com"));
    }

    // =========================================================================
    // GET /auth/me
    // =========================================================================

    @Test
    @WithMockUser(username = "current@example.com")
    @DisplayName("GET /auth/me: Should return current user profile when authenticated")
    void currentUser_WhenAuthenticated_ShouldReturnUserProfile() throws Exception {
        com.example.devify_backend.user.dto.UserResponse response = new com.example.devify_backend.user.dto.UserResponse(
            2L, "Current User", "current@example.com", com.example.devify_backend.user.enums.Role.USER, true, true
        );

        when(authService.getCurrentUser("current@example.com")).thenReturn(response);

        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.email").value("current@example.com"))
                .andExpect(jsonPath("$.name").value("Current User"));
    }

    // =========================================================================
    // POST /auth/change-password
    // =========================================================================

    @Test
    @WithMockUser(username = "current@example.com")
    @DisplayName("POST /auth/change-password: Should change password and return 200 OK")
    void changePassword_WhenValid_ShouldReturn200OK() throws Exception {
        com.example.devify_backend.auth.dto.ChangePasswordRequest request = new com.example.devify_backend.auth.dto.ChangePasswordRequest(
            "OldPassword123!", "NewPassword123!"
        );
        com.example.devify_backend.auth.dto.ChangePasswordResponse response = new com.example.devify_backend.auth.dto.ChangePasswordResponse(
            "Password changed successfully. Please log in again.", true
        );

        when(authService.changePassword(eq("current@example.com"), any())).thenReturn(response);

        mockMvc.perform(post("/auth/change-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password changed successfully. Please log in again."));
    }
}
