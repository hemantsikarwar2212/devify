package com.example.devify_backend.passwordreset.controller;

import com.example.devify_backend.passwordreset.dto.ForgotPasswordRequest;
import com.example.devify_backend.passwordreset.dto.ForgotPasswordResponse;
import com.example.devify_backend.passwordreset.dto.ResetPasswordRequest;
import com.example.devify_backend.passwordreset.dto.ResetPasswordResponse;
import com.example.devify_backend.passwordreset.service.PasswordResetService;
import com.example.devify_backend.security.CustomUserDetailsService;
import com.example.devify_backend.security.JwtAuthenticationEntryPoint;
import com.example.devify_backend.security.JwtService;
import com.example.devify_backend.security.SecurityConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PasswordResetController.class)
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class})
class PasswordResetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PasswordResetService passwordResetService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private com.example.devify_backend.security.oauth2.handler.OAuth2AuthenticationSuccessHandler oauth2SuccessHandler;

    @MockitoBean
    private com.example.devify_backend.security.oauth2.handler.OAuth2AuthenticationFailureHandler oauth2FailureHandler;

    // =========================================================================
    // POST /auth/forgot-password
    // =========================================================================

    @Test
    @DisplayName("POST /auth/forgot-password: Should return 200 OK when request email is valid")
    void forgotPassword_WhenValidEmail_ShouldReturn200OK() throws Exception {
        ForgotPasswordRequest request = new ForgotPasswordRequest("user@example.com");
        ForgotPasswordResponse response = new ForgotPasswordResponse("If an account with that email exists, a password reset email has been sent.");

        when(passwordResetService.forgotPassword(any(ForgotPasswordRequest.class))).thenReturn(response);

        mockMvc.perform(post("/auth/forgot-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("If an account with that email exists, a password reset email has been sent."));

        verify(passwordResetService, times(1)).forgotPassword(any(ForgotPasswordRequest.class));
    }

    @Test
    @DisplayName("POST /auth/forgot-password: Should return 400 Bad Request when email is invalid")
    void forgotPassword_WhenInvalidEmail_ShouldReturn400BadRequest() throws Exception {
        ForgotPasswordRequest request = new ForgotPasswordRequest("not-an-email");

        mockMvc.perform(post("/auth/forgot-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(passwordResetService, never()).forgotPassword(any());
    }

    // =========================================================================
    // POST /auth/reset-password
    // =========================================================================

    @Test
    @DisplayName("POST /auth/reset-password: Should return 200 OK when token and new password are valid")
    void resetPassword_WhenValidTokenAndPassword_ShouldReturn200OK() throws Exception {
        ResetPasswordRequest request = new ResetPasswordRequest("valid-token-uuid", "NewStrongPass123!");
        ResetPasswordResponse response = new ResetPasswordResponse("Password reset successfully.");

        when(passwordResetService.resetPassword(any(ResetPasswordRequest.class))).thenReturn(response);

        mockMvc.perform(post("/auth/reset-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password reset successfully."));

        verify(passwordResetService, times(1)).resetPassword(any(ResetPasswordRequest.class));
    }

    @Test
    @DisplayName("POST /auth/reset-password: Should return 400 Bad Request when password is weak")
    void resetPassword_WhenWeakPassword_ShouldReturn400BadRequest() throws Exception {
        ResetPasswordRequest request = new ResetPasswordRequest("valid-token-uuid", "weak");

        mockMvc.perform(post("/auth/reset-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(passwordResetService, never()).resetPassword(any());
    }
}
