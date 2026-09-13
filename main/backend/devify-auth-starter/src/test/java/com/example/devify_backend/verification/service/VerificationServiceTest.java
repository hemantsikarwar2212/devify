package com.example.devify_backend.verification.service;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.exception.verificationException.EmailAlreadyVerifiedException;
import com.example.devify_backend.exception.verificationException.InvalidVerificationTokenException;
import com.example.devify_backend.exception.verificationException.VerificationTokenExpiredException;
import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.security.SecurityConstants;
import com.example.devify_backend.security.util.TokenGenerator;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.repository.UserRepository;
import com.example.devify_backend.verification.dto.ResendVerificationRequest;
import com.example.devify_backend.verification.dto.ResendVerificationResponse;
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

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTest {

    @Mock
    private EmailVerificationTokenRepository tokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MailService mailService;

    @Mock
    private TokenGenerator tokenGenerator;

    @Spy
    private AppProperties appProperties = new AppProperties();

    @InjectMocks
    private VerificationService verificationService;

    private User testUser;
    private EmailVerificationToken testToken;

    @BeforeEach
    void setUp() {
        appProperties.setBaseUrl("http://localhost:8080");
        appProperties.getVerification().setExpiration(Duration.ofHours(24));

        testUser = new User();
        testUser.setId(1L);
        testUser.setEmail("user@example.com");
        testUser.setEnabled(false);
        testUser.setEmailVerified(false);

        testToken = EmailVerificationToken.builder()
                .id(UUID.randomUUID())
                .user(testUser)
                .token("valid-raw-token")
                .createdAt(LocalDateTime.now().minusHours(1))
                .expiresAt(LocalDateTime.now().plusHours(23))
                .revoked(false)
                .verifiedAt(null)
                .build();
    }

    // =========================================================================
    // createVerificationToken() Tests
    // =========================================================================

    @Test
    @DisplayName("createVerificationToken: Should build and save verification token")
    void createVerificationToken_ShouldCreateAndSaveToken() {
        // Arrange
        when(tokenGenerator.generateToken()).thenReturn("mock-generated-token");
        when(tokenGenerator.generateOtp()).thenReturn("123456");
        when(tokenGenerator.hashOtp("123456")).thenReturn("mock-hashed-otp");
        when(tokenRepository.save(any(EmailVerificationToken.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        EmailVerificationToken createdToken = verificationService.createVerificationToken(testUser);

        // Assert
        assertNotNull(createdToken);
        assertEquals("mock-generated-token", createdToken.getToken());
        assertEquals("mock-hashed-otp", createdToken.getOtp());
        assertEquals("123456", createdToken.getRawOtp());
        assertEquals(testUser, createdToken.getUser());
        assertFalse(createdToken.isRevoked());
        assertNotNull(createdToken.getExpiresAt());
        verify(tokenRepository, times(1)).save(any(EmailVerificationToken.class));
    }

    // =========================================================================
    // verifyEmailToken() Tests
    // =========================================================================

    @Test
    @DisplayName("verifyEmailToken: Should enable user and mark verified when token is valid")
    void verifyEmailToken_WhenTokenIsValid_ShouldEnableUserAndMarkVerified() {
        // Arrange
        when(tokenRepository.findByToken("valid-raw-token")).thenReturn(Optional.of(testToken));

        // Act
        verificationService.verifyEmailToken("valid-raw-token");

        // Assert
        assertTrue(testUser.isEnabled());
        assertTrue(testUser.isEmailVerified());
        assertNotNull(testToken.getVerifiedAt());
        verify(tokenRepository, times(1)).findByToken("valid-raw-token");
    }

    @Test
    @DisplayName("verifyEmailToken: Should throw InvalidVerificationTokenException when token not found")
    void verifyEmailToken_WhenTokenNotFound_ShouldThrowInvalidVerificationTokenException() {
        // Arrange
        when(tokenRepository.findByToken("invalid-token")).thenReturn(Optional.empty());

        // Act & Assert
        InvalidVerificationTokenException exception = assertThrows(
                InvalidVerificationTokenException.class,
                () -> verificationService.verifyEmailToken("invalid-token")
        );

        assertEquals("Invalid Verification Token", exception.getMessage());
    }

    @Test
    @DisplayName("verifyEmailToken: Should throw InvalidVerificationTokenException when token is revoked")
    void verifyEmailToken_WhenTokenIsRevoked_ShouldThrowInvalidVerificationTokenException() {
        // Arrange
        testToken.setRevoked(true);
        when(tokenRepository.findByToken("revoked-token")).thenReturn(Optional.of(testToken));

        // Act & Assert
        InvalidVerificationTokenException exception = assertThrows(
                InvalidVerificationTokenException.class,
                () -> verificationService.verifyEmailToken("revoked-token")
        );

        assertEquals("Verification token has been revoked.", exception.getMessage());
        assertFalse(testUser.isEnabled());
    }

    @Test
    @DisplayName("verifyEmailToken: Should throw EmailAlreadyVerifiedException when token is already verified")
    void verifyEmailToken_WhenTokenAlreadyVerified_ShouldThrowEmailAlreadyVerifiedException() {
        // Arrange
        testToken.setVerifiedAt(LocalDateTime.now().minusHours(2));
        when(tokenRepository.findByToken("verified-token")).thenReturn(Optional.of(testToken));

        // Act & Assert
        EmailAlreadyVerifiedException exception = assertThrows(
                EmailAlreadyVerifiedException.class,
                () -> verificationService.verifyEmailToken("verified-token")
        );

        assertEquals("Email is already verified", exception.getMessage());
    }

    @Test
    @DisplayName("verifyEmailToken: Should throw VerificationTokenExpiredException when token is expired")
    void verifyEmailToken_WhenTokenIsExpired_ShouldThrowVerificationTokenExpiredException() {
        // Arrange
        testToken.setExpiresAt(LocalDateTime.now().minusMinutes(10));
        when(tokenRepository.findByToken("expired-token")).thenReturn(Optional.of(testToken));

        // Act & Assert
        VerificationTokenExpiredException exception = assertThrows(
                VerificationTokenExpiredException.class,
                () -> verificationService.verifyEmailToken("expired-token")
        );

        assertEquals("Verification token has expired", exception.getMessage());
        assertFalse(testUser.isEnabled());
    }

    // =========================================================================
    // resendVerificationEmail() Tests
    // =========================================================================

    @Test
    @DisplayName("resendVerificationEmail: Should revoke active tokens, issue new token and send email")
    void resendVerificationEmail_WhenUserExistsAndUnverified_ShouldRevokeOldTokensAndSendEmail() {
        // Arrange
        ResendVerificationRequest request = new ResendVerificationRequest("user@example.com");

        EmailVerificationToken oldActiveToken = EmailVerificationToken.builder()
                .id(UUID.randomUUID())
                .user(testUser)
                .token("old-token")
                .revoked(false)
                .verifiedAt(null)
                .build();

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(testUser));
        when(tokenRepository.findAllByUser(testUser)).thenReturn(List.of(oldActiveToken));
        when(tokenGenerator.generateToken()).thenReturn("new-generated-token");
        when(tokenGenerator.generateOtp()).thenReturn("654321");
        when(tokenGenerator.hashOtp("654321")).thenReturn("mock-hashed-otp");
        when(tokenRepository.save(any(EmailVerificationToken.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        ResendVerificationResponse response = verificationService.resendVerificationEmail(request);

        // Assert
        assertNotNull(response);
        assertEquals("If an account exists with that email, a verification email has been sent.", response.message());
        assertTrue(oldActiveToken.isRevoked());
        assertNotNull(oldActiveToken.getRevokedAt());

        String expectedLink = "http://localhost:8080" + SecurityConstants.VERIFY_EMAIL_ENDPOINT + "new-generated-token";
        verify(mailService, times(1)).sendVerificationEmail("user@example.com", expectedLink, "654321");
    }

    @Test
    @DisplayName("resendVerificationEmail: Should return generic response without sending email when user not found")
    void resendVerificationEmail_WhenUserNotFound_ShouldReturnGenericResponse() {
        // Arrange
        ResendVerificationRequest request = new ResendVerificationRequest("unknown@example.com");
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        // Act
        ResendVerificationResponse response = verificationService.resendVerificationEmail(request);

        // Assert
        assertNotNull(response);
        assertEquals("If an account exists with that email, a verification email has been sent.", response.message());
        verify(mailService, never()).sendVerificationEmail(anyString(), anyString(), anyString());
        verify(tokenRepository, never()).save(any());
    }

    @Test
    @DisplayName("resendVerificationEmail: Should throw EmailAlreadyVerifiedException when user email is verified")
    void resendVerificationEmail_WhenUserAlreadyVerified_ShouldThrowEmailAlreadyVerifiedException() {
        // Arrange
        testUser.setEmailVerified(true);
        ResendVerificationRequest request = new ResendVerificationRequest("user@example.com");

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(testUser));

        // Act & Assert
        EmailAlreadyVerifiedException exception = assertThrows(
                EmailAlreadyVerifiedException.class,
                () -> verificationService.resendVerificationEmail(request)
        );

        assertEquals("Email is already verified.", exception.getMessage());
        verify(mailService, never()).sendVerificationEmail(anyString(), anyString(), anyString());
    }
}
