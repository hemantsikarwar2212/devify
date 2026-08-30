package com.example.devify_backend.passwordreset.service;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.exception.passwordResetException.InvalidPasswordResetTokenException;
import com.example.devify_backend.exception.passwordResetException.PasswordResetTokenExpiredException;
import com.example.devify_backend.exception.passwordResetException.PasswordResetTokenRevokedException;
import com.example.devify_backend.exception.passwordResetException.PasswordResetTokenUsedException;
import com.example.devify_backend.exception.passwordResetException.SamePasswordException;
import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.passwordreset.dto.ForgotPasswordRequest;
import com.example.devify_backend.passwordreset.dto.ForgotPasswordResponse;
import com.example.devify_backend.passwordreset.dto.ResetPasswordRequest;
import com.example.devify_backend.passwordreset.dto.ResetPasswordResponse;
import com.example.devify_backend.passwordreset.entity.PasswordResetToken;
import com.example.devify_backend.passwordreset.repository.PasswordResetTokenRepository;
import com.example.devify_backend.security.SecurityConstants;
import com.example.devify_backend.security.util.TokenGenerator;
import com.example.devify_backend.session.service.SessionService;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private PasswordResetTokenRepository resetTokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MailService mailService;

    @Mock
    private SessionService sessionService;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private TokenGenerator tokenGenerator;

    @Spy
    private AppProperties appProperties = new AppProperties();

    @InjectMocks
    private PasswordResetService passwordResetService;

    private User testUser;
    private PasswordResetToken testResetToken;

    @BeforeEach
    void setUp() {
        appProperties.setBaseUrl("http://localhost:8080");
        appProperties.getPasswordReset().setExpiration(Duration.ofMinutes(15));

        testUser = new User();
        testUser.setId(1L);
        testUser.setEmail("user@example.com");
        testUser.setPassword("encodedOldPassword123");

        testResetToken = PasswordResetToken.builder()
                .id(UUID.randomUUID())
                .user(testUser)
                .token("valid-reset-token")
                .createdAt(LocalDateTime.now().minusMinutes(5))
                .expiresAt(LocalDateTime.now().plusMinutes(10))
                .revoked(false)
                .usedAt(null)
                .build();
    }

    // =========================================================================
    // forgotPassword() Tests
    // =========================================================================

    @Test
    @DisplayName("forgotPassword: Should generate token and send email when user exists")
    void forgotPassword_WhenUserExists_ShouldGenerateTokenAndSendEmail() {
        // Arrange
        ForgotPasswordRequest request = new ForgotPasswordRequest("user@example.com");

        PasswordResetToken oldActiveToken = PasswordResetToken.builder()
                .id(UUID.randomUUID())
                .user(testUser)
                .token("old-reset-token")
                .createdAt(LocalDateTime.now().minusMinutes(10))
                .expiresAt(LocalDateTime.now().plusMinutes(5))
                .revoked(false)
                .usedAt(null)
                .build();

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(testUser));
        when(resetTokenRepository.findAllByUser(testUser)).thenReturn(List.of(oldActiveToken));
        when(tokenGenerator.generateToken()).thenReturn("mock-generated-token");
        when(resetTokenRepository.save(any(PasswordResetToken.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        ForgotPasswordResponse response = passwordResetService.forgotPassword(request);

        // Assert
        assertNotNull(response);
        assertEquals("If an account with that email exists, a password reset email has been sent.", response.message());
        assertTrue(oldActiveToken.isRevoked());
        assertNotNull(oldActiveToken.getRevokedAt());

        String expectedLink = "http://localhost:8080" + SecurityConstants.RESET_PASSWORD_ENDPOINT + "mock-generated-token";
        verify(mailService, times(1)).sendPasswordResetEmail("user@example.com", expectedLink);
    }

    @Test
    @DisplayName("forgotPassword: Should return generic response without sending email when user not found")
    void forgotPassword_WhenUserNotFound_ShouldReturnGenericResponse() {
        // Arrange
        ForgotPasswordRequest request = new ForgotPasswordRequest("unknown@example.com");
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        // Act
        ForgotPasswordResponse response = passwordResetService.forgotPassword(request);

        // Assert
        assertNotNull(response);
        assertEquals("If an account with that email exists, a password reset email has been sent.", response.message());
        verify(mailService, never()).sendPasswordResetEmail(anyString(), anyString());
        verify(resetTokenRepository, never()).save(any());
    }

    // =========================================================================
    // resetPassword() Tests
    // =========================================================================

    @Test
    @DisplayName("resetPassword: Should update password, revoke sessions, and mark token used when token is valid")
    void resetPassword_WhenTokenIsValidAndNewPassword_ShouldUpdatePasswordAndRevokeSessions() {
        // Arrange
        ResetPasswordRequest request = new ResetPasswordRequest("valid-reset-token", "NewSecurePassword123!");

        when(resetTokenRepository.findByToken("valid-reset-token")).thenReturn(Optional.of(testResetToken));
        when(passwordEncoder.matches("NewSecurePassword123!", "encodedOldPassword123")).thenReturn(false);
        when(passwordEncoder.encode("NewSecurePassword123!")).thenReturn("encodedNewPassword123");

        // Act
        ResetPasswordResponse response = passwordResetService.resetPassword(request);

        // Assert
        assertNotNull(response);
        assertEquals("Password reset successfully.", response.message());
        assertEquals("encodedNewPassword123", testUser.getPassword());
        assertTrue(testResetToken.isRevoked());
        assertNotNull(testResetToken.getUsedAt());
        assertNotNull(testResetToken.getRevokedAt());

        verify(sessionService, times(1)).revokeAllSessions(testUser);
    }

    @Test
    @DisplayName("resetPassword: Should throw InvalidPasswordResetTokenException when token not found")
    void resetPassword_WhenTokenNotFound_ShouldThrowInvalidPasswordResetTokenException() {
        // Arrange
        ResetPasswordRequest request = new ResetPasswordRequest("invalid-token", "NewSecurePassword123!");
        when(resetTokenRepository.findByToken("invalid-token")).thenReturn(Optional.empty());

        // Act & Assert
        InvalidPasswordResetTokenException exception = assertThrows(
                InvalidPasswordResetTokenException.class,
                () -> passwordResetService.resetPassword(request)
        );

        assertEquals("Invalid password reset token.", exception.getMessage());
        verify(sessionService, never()).revokeAllSessions(any());
    }

    @Test
    @DisplayName("resetPassword: Should throw PasswordResetTokenRevokedException when token is revoked")
    void resetPassword_WhenTokenIsRevoked_ShouldThrowPasswordResetTokenRevokedException() {
        // Arrange
        testResetToken.setRevoked(true);
        ResetPasswordRequest request = new ResetPasswordRequest("revoked-token", "NewSecurePassword123!");
        when(resetTokenRepository.findByToken("revoked-token")).thenReturn(Optional.of(testResetToken));

        // Act & Assert
        PasswordResetTokenRevokedException exception = assertThrows(
                PasswordResetTokenRevokedException.class,
                () -> passwordResetService.resetPassword(request)
        );

        assertEquals("Password reset token has been revoked.", exception.getMessage());
        verify(sessionService, never()).revokeAllSessions(any());
    }

    @Test
    @DisplayName("resetPassword: Should throw PasswordResetTokenUsedException when token was already used")
    void resetPassword_WhenTokenAlreadyUsed_ShouldThrowPasswordResetTokenUsedException() {
        // Arrange
        testResetToken.setUsedAt(LocalDateTime.now().minusHours(1));
        ResetPasswordRequest request = new ResetPasswordRequest("used-token", "NewSecurePassword123!");
        when(resetTokenRepository.findByToken("used-token")).thenReturn(Optional.of(testResetToken));

        // Act & Assert
        PasswordResetTokenUsedException exception = assertThrows(
                PasswordResetTokenUsedException.class,
                () -> passwordResetService.resetPassword(request)
        );

        assertEquals("Password reset token has already been used.", exception.getMessage());
        verify(sessionService, never()).revokeAllSessions(any());
    }

    @Test
    @DisplayName("resetPassword: Should throw PasswordResetTokenExpiredException when token has expired")
    void resetPassword_WhenTokenIsExpired_ShouldThrowPasswordResetTokenExpiredException() {
        // Arrange
        testResetToken.setExpiresAt(LocalDateTime.now().minusMinutes(5));
        ResetPasswordRequest request = new ResetPasswordRequest("expired-token", "NewSecurePassword123!");
        when(resetTokenRepository.findByToken("expired-token")).thenReturn(Optional.of(testResetToken));

        // Act & Assert
        PasswordResetTokenExpiredException exception = assertThrows(
                PasswordResetTokenExpiredException.class,
                () -> passwordResetService.resetPassword(request)
        );

        assertEquals("Password reset token has expired.", exception.getMessage());
        verify(sessionService, never()).revokeAllSessions(any());
    }

    @Test
    @DisplayName("resetPassword: Should throw SamePasswordException when new password matches old password")
    void resetPassword_WhenNewPasswordMatchesOldPassword_ShouldThrowSamePasswordException() {
        // Arrange
        ResetPasswordRequest request = new ResetPasswordRequest("valid-reset-token", "SamePassword123!");
        when(resetTokenRepository.findByToken("valid-reset-token")).thenReturn(Optional.of(testResetToken));
        when(passwordEncoder.matches("SamePassword123!", "encodedOldPassword123")).thenReturn(true);

        // Act & Assert
        SamePasswordException exception = assertThrows(
                SamePasswordException.class,
                () -> passwordResetService.resetPassword(request)
        );

        assertEquals("New password must be different from the current password.", exception.getMessage());
        verify(sessionService, never()).revokeAllSessions(any());
        assertNull(testResetToken.getUsedAt());
    }
}
