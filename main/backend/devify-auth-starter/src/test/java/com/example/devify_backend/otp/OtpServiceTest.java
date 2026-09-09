package com.example.devify_backend.otp;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.exception.passwordResetException.InvalidPasswordResetTokenException;
import com.example.devify_backend.exception.verificationException.EmailAlreadyVerifiedException;
import com.example.devify_backend.exception.verificationException.InvalidVerificationTokenException;
import com.example.devify_backend.exception.verificationException.VerificationTokenExpiredException;
import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.otp.dto.OtpResponse;
import com.example.devify_backend.otp.dto.ResetPasswordOtpRequest;
import com.example.devify_backend.otp.service.OtpService;
import com.example.devify_backend.passwordreset.entity.PasswordResetToken;
import com.example.devify_backend.passwordreset.repository.PasswordResetTokenRepository;
import com.example.devify_backend.security.util.TokenGenerator;
import com.example.devify_backend.session.service.SessionService;
import com.example.devify_backend.user.enums.Role;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.repository.UserRepository;
import com.example.devify_backend.verification.entity.EmailVerificationToken;
import com.example.devify_backend.verification.repository.EmailVerificationTokenRepository;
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
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OtpServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailVerificationTokenRepository verificationTokenRepository;

    @Mock
    private PasswordResetTokenRepository resetTokenRepository;

    @Mock
    private MailService mailService;

    @Mock
    private SessionService sessionService;

    @Spy
    private BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Spy
    private TokenGenerator tokenGenerator = new TokenGenerator();

    @Spy
    private AppProperties appProperties = new AppProperties();

    @InjectMocks
    private OtpService otpService;

    private User testUser;
    private EmailVerificationToken testVerificationToken;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setEmail("alex@example.com");
        testUser.setName("Alex");
        testUser.setPassword(passwordEncoder.encode("OldPassword123!"));
        testUser.setRole(Role.USER);
        testUser.setEnabled(false);
        testUser.setEmailVerified(false);

        String hashedOtp = tokenGenerator.hashOtp("123456");
        testVerificationToken = EmailVerificationToken.builder()
                .id(UUID.randomUUID())
                .user(testUser)
                .token("test-raw-token")
                .otp(hashedOtp)
                .otpAttempts(0)
                .createdAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusMinutes(10))
                .revoked(false)
                .build();
    }

    @Test
    @DisplayName("verifyEmailOtp: Should verify user successfully when OTP matches")
    void verifyEmailOtp_WhenValid_ShouldVerifyUser() {
        when(userRepository.findByEmail("alex@example.com")).thenReturn(Optional.of(testUser));
        when(verificationTokenRepository.findTopByUserAndRevokedFalseOrderByCreatedAtDesc(testUser))
                .thenReturn(Optional.of(testVerificationToken));

        OtpResponse response = otpService.verifyEmailOtp("alex@example.com", "123456");

        assertNotNull(response);
        assertEquals("Email verified successfully.", response.message());
        assertTrue(testUser.isEmailVerified());
        assertTrue(testUser.isEnabled());
        assertNotNull(testVerificationToken.getVerifiedAt());
        verify(userRepository).save(testUser);
        verify(verificationTokenRepository).save(testVerificationToken);
    }

    @Test
    @DisplayName("verifyEmailOtp: Should throw when OTP is wrong and increment attempts")
    void verifyEmailOtp_WhenWrongOtp_ShouldIncrementAttemptsAndThrow() {
        when(userRepository.findByEmail("alex@example.com")).thenReturn(Optional.of(testUser));
        when(verificationTokenRepository.findTopByUserAndRevokedFalseOrderByCreatedAtDesc(testUser))
                .thenReturn(Optional.of(testVerificationToken));

        assertThrows(InvalidVerificationTokenException.class, () ->
                otpService.verifyEmailOtp("alex@example.com", "999999"));

        assertEquals(1, testVerificationToken.getOtpAttempts());
        verify(verificationTokenRepository).save(testVerificationToken);
    }

    @Test
    @DisplayName("verifyEmailOtp: Should revoke token and throw when attempts >= 5")
    void verifyEmailOtp_WhenMaxAttemptsExceeded_ShouldRevokeAndThrow() {
        testVerificationToken.setOtpAttempts(5);
        when(userRepository.findByEmail("alex@example.com")).thenReturn(Optional.of(testUser));
        when(verificationTokenRepository.findTopByUserAndRevokedFalseOrderByCreatedAtDesc(testUser))
                .thenReturn(Optional.of(testVerificationToken));

        InvalidVerificationTokenException ex = assertThrows(InvalidVerificationTokenException.class, () ->
                otpService.verifyEmailOtp("alex@example.com", "123456"));

        assertTrue(ex.getMessage().contains("Too many incorrect attempts"));
        assertTrue(testVerificationToken.isRevoked());
    }

    @Test
    @DisplayName("verifyEmailOtp: Should throw when OTP expired")
    void verifyEmailOtp_WhenExpired_ShouldThrow() {
        testVerificationToken.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(userRepository.findByEmail("alex@example.com")).thenReturn(Optional.of(testUser));
        when(verificationTokenRepository.findTopByUserAndRevokedFalseOrderByCreatedAtDesc(testUser))
                .thenReturn(Optional.of(testVerificationToken));

        assertThrows(VerificationTokenExpiredException.class, () ->
                otpService.verifyEmailOtp("alex@example.com", "123456"));
    }

    @Test
    @DisplayName("resetPasswordWithOtp: Should reset password and revoke sessions")
    void resetPasswordWithOtp_WhenValid_ShouldResetPassword() {
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .id(UUID.randomUUID())
                .user(testUser)
                .token("reset-token")
                .otp(tokenGenerator.hashOtp("654321"))
                .otpAttempts(0)
                .createdAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusMinutes(10))
                .revoked(false)
                .build();

        when(userRepository.findByEmail("alex@example.com")).thenReturn(Optional.of(testUser));
        when(resetTokenRepository.findTopByUserAndRevokedFalseOrderByCreatedAtDesc(testUser))
                .thenReturn(Optional.of(resetToken));

        ResetPasswordOtpRequest request = new ResetPasswordOtpRequest("alex@example.com", "654321", "BrandNewPassword123!");
        OtpResponse response = otpService.resetPasswordWithOtp(request);

        assertNotNull(response);
        assertEquals("Password reset successfully.", response.message());
        assertTrue(passwordEncoder.matches("BrandNewPassword123!", testUser.getPassword()));
        verify(sessionService).revokeAllSessions(testUser);
        assertNotNull(resetToken.getUsedAt());
    }
}
