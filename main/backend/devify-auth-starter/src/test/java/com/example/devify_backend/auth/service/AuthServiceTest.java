package com.example.devify_backend.auth.service;

import com.example.devify_backend.auth.dto.LoginRequest;
import com.example.devify_backend.auth.dto.LoginResponse;
import com.example.devify_backend.auth.dto.LogoutRequest;
import com.example.devify_backend.auth.dto.LogoutResponse;
import com.example.devify_backend.auth.dto.RefreshRequest;
import com.example.devify_backend.auth.dto.RefreshResponse;
import com.example.devify_backend.exception.authException.InvalidCredentialsException;
import com.example.devify_backend.exception.sessionException.SessionAccessDeniedException;
import com.example.devify_backend.exception.sessionException.SessionNotFoundException;
import com.example.devify_backend.exception.verificationException.EmailNotVerifiedException;
import com.example.devify_backend.security.JwtService;
import com.example.devify_backend.session.dto.SessionResponse;
import com.example.devify_backend.session.entity.Session;
import com.example.devify_backend.session.service.SessionService;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.enums.Role;
import com.example.devify_backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private SessionService sessionService;

    @InjectMocks
    private AuthService authService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setName("Test User");
        testUser.setEmail("user@example.com");
        testUser.setPassword("encodedPassword123");
        testUser.setRole(Role.USER);
        testUser.setEnabled(true);
        testUser.setEmailVerified(true);
    }

    // =========================================================================
    // login() Tests
    // =========================================================================

    @Test
    @DisplayName("login: Should return tokens when credentials are valid and email is verified")
    void login_WhenCredentialsAreValid_ShouldReturnTokens() {
        // Arrange
        LoginRequest request = new LoginRequest();
        request.email = "user@example.com";
        request.password = "rawPassword123";

        Session mockSession = new Session();
        mockSession.setRefreshToken("mock-refresh-token");

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("rawPassword123", "encodedPassword123")).thenReturn(true);
        when(jwtService.generateToken(testUser)).thenReturn("mock-access-token");
        when(sessionService.createSession(testUser)).thenReturn(mockSession);

        // Act
        LoginResponse response = authService.login(request);

        // Assert
        assertNotNull(response);
        assertEquals("mock-access-token", response.getAccessToken());
        assertEquals("mock-refresh-token", response.getRefreshToken());
        verify(userRepository, times(1)).findByEmail("user@example.com");
        verify(passwordEncoder, times(1)).matches("rawPassword123", "encodedPassword123");
        verify(jwtService, times(1)).generateToken(testUser);
        verify(sessionService, times(1)).createSession(testUser);
    }

    @Test
    @DisplayName("login: Should throw InvalidCredentialsException when email is not found")
    void login_WhenEmailNotFound_ShouldThrowInvalidCredentialsException() {
        // Arrange
        LoginRequest request = new LoginRequest();
        request.email = "unknown@example.com";
        request.password = "rawPassword123";

        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(request)
        );

        assertEquals("Invalid email or password", exception.getMessage());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generateToken(any());
        verify(sessionService, never()).createSession(any());
    }

    @Test
    @DisplayName("login: Should throw InvalidCredentialsException when password does not match")
    void login_WhenPasswordIncorrect_ShouldThrowInvalidCredentialsException() {
        // Arrange
        LoginRequest request = new LoginRequest();
        request.email = "user@example.com";
        request.password = "wrongPassword";

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrongPassword", "encodedPassword123")).thenReturn(false);

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(request)
        );

        assertEquals("Invalid email or password", exception.getMessage());
        verify(jwtService, never()).generateToken(any());
        verify(sessionService, never()).createSession(any());
    }

    @Test
    @DisplayName("login: Should throw EmailNotVerifiedException when user is disabled")
    void login_WhenEmailNotVerified_ShouldThrowEmailNotVerifiedException() {
        // Arrange
        testUser.setEnabled(false);
        LoginRequest request = new LoginRequest();
        request.email = "user@example.com";
        request.password = "rawPassword123";

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("rawPassword123", "encodedPassword123")).thenReturn(true);

        // Act & Assert
        EmailNotVerifiedException exception = assertThrows(
                EmailNotVerifiedException.class,
                () -> authService.login(request)
        );

        assertEquals("Please verify your email before logging in.", exception.getMessage());
        verify(jwtService, never()).generateToken(any());
        verify(sessionService, never()).createSession(any());
    }

    // =========================================================================
    // refresh() Tests
    // =========================================================================

    @Test
    @DisplayName("refresh: Should rotate tokens, preserve device metadata, and revoke old session")
    void refresh_WhenRefreshTokenIsValid_ShouldRotateTokensAndRetainMetadata() {
        // Arrange
        RefreshRequest request = new RefreshRequest();
        request.setRefreshToken("old-refresh-token");

        Session validOldSession = new Session();
        validOldSession.setUser(testUser);
        validOldSession.setRefreshToken("old-refresh-token");
        validOldSession.setIpAddress("192.168.1.50");
        validOldSession.setUserAgent("Mozilla/5.0 Mobile");

        Session newSession = new Session();
        newSession.setUser(testUser);
        newSession.setRefreshToken("new-refresh-token");

        when(sessionService.validateSession("old-refresh-token")).thenReturn(validOldSession);
        when(jwtService.generateToken(testUser)).thenReturn("new-access-token");
        when(sessionService.createSession(testUser, "192.168.1.50", "Mozilla/5.0 Mobile")).thenReturn(newSession);

        // Act
        RefreshResponse response = authService.refresh(request);

        // Assert
        assertNotNull(response);
        assertEquals("new-access-token", response.getAccessToken());
        assertEquals("new-refresh-token", response.getRefreshToken());
        verify(sessionService, times(1)).validateSession("old-refresh-token");
        verify(jwtService, times(1)).generateToken(testUser);
        verify(sessionService, times(1)).createSession(testUser, "192.168.1.50", "Mozilla/5.0 Mobile");
        verify(sessionService, times(1)).revokeSession("old-refresh-token");
    }

    @Test
    @DisplayName("refresh: Should propagate exception when session is invalid")
    void refresh_WhenSessionIsInvalid_ShouldThrowException() {
        // Arrange
        RefreshRequest request = new RefreshRequest();
        request.setRefreshToken("invalid-token");

        when(sessionService.validateSession("invalid-token"))
                .thenThrow(new SessionNotFoundException("Session not found"));

        // Act & Assert
        SessionNotFoundException exception = assertThrows(
                SessionNotFoundException.class,
                () -> authService.refresh(request)
        );

        assertEquals("Session not found", exception.getMessage());
        verify(jwtService, never()).generateToken(any());
        verify(sessionService, never()).revokeSession(anyString());
    }

    // =========================================================================
    // logout() Tests
    // =========================================================================

    @Test
    @DisplayName("logout: Should revoke session and return success response")
    void logout_WhenRefreshTokenProvided_ShouldRevokeSession() {
        // Arrange
        LogoutRequest request = new LogoutRequest();
        request.setRefreshToken("valid-refresh-token");

        // Act
        LogoutResponse response = authService.logout(request);

        // Assert
        assertNotNull(response);
        assertEquals("Logged out successfully", response.getMessage());
        verify(sessionService, times(1)).revokeSession("valid-refresh-token");
    }

    // =========================================================================
    // getMySessions() Tests
    // =========================================================================

    @Test
    @DisplayName("getMySessions: Should return list of active sessions for existing user")
    void getMySessions_WhenUserExists_ShouldReturnSessions() {
        // Arrange
        SessionResponse sessionResponse = new SessionResponse(1L, "2026-07-21T10:00:00", "2026-07-21T11:00:00", false);
        List<SessionResponse> expectedSessions = List.of(sessionResponse);

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(testUser));
        when(sessionService.getUserSessions(testUser)).thenReturn(expectedSessions);

        // Act
        List<SessionResponse> actualSessions = authService.getMySessions("user@example.com");

        // Assert
        assertNotNull(actualSessions);
        assertEquals(1, actualSessions.size());
        assertEquals(expectedSessions, actualSessions);
        verify(userRepository, times(1)).findByEmail("user@example.com");
        verify(sessionService, times(1)).getUserSessions(testUser);
    }

    @Test
    @DisplayName("getMySessions: Should throw InvalidCredentialsException when user not found")
    void getMySessions_WhenUserNotFound_ShouldThrowInvalidCredentialsException() {
        // Arrange
        when(userRepository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.getMySessions("nonexistent@example.com")
        );

        assertEquals("User not found", exception.getMessage());
        verify(sessionService, never()).getUserSessions(any());
    }

    // =========================================================================
    // logoutDevice() Tests
    // =========================================================================

    @Test
    @DisplayName("logoutDevice: Should revoke session when session belongs to caller")
    void logoutDevice_WhenSessionBelongsToCaller_ShouldRevokeSession() {
        // Arrange
        Long sessionId = 100L;

        Session activeSession = new Session();
        activeSession.setId(sessionId);
        activeSession.setUser(testUser);
        activeSession.setRevoked(false);

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(testUser));
        when(sessionService.findSessionById(sessionId)).thenReturn(activeSession);

        // Act
        LogoutResponse response = authService.logoutDevice(sessionId, "user@example.com");

        // Assert
        assertNotNull(response);
        assertEquals("Session logged out successfully", response.getMessage());
        verify(sessionService, times(1)).revokeSessionById(sessionId);
    }

    @Test
    @DisplayName("logoutDevice: Should return early message when session is already revoked")
    void logoutDevice_WhenSessionAlreadyRevoked_ShouldReturnAlreadyLoggedOut() {
        // Arrange
        Long sessionId = 100L;

        Session revokedSession = new Session();
        revokedSession.setId(sessionId);
        revokedSession.setUser(testUser);
        revokedSession.setRevoked(true);

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(testUser));
        when(sessionService.findSessionById(sessionId)).thenReturn(revokedSession);

        // Act
        LogoutResponse response = authService.logoutDevice(sessionId, "user@example.com");

        // Assert
        assertNotNull(response);
        assertEquals("Session already logged out", response.getMessage());
        verify(sessionService, never()).revokeSessionById(anyLong());
    }

    @Test
    @DisplayName("logoutDevice: Should throw SessionAccessDeniedException when session belongs to another user")
    void logoutDevice_WhenSessionBelongsToOtherUser_ShouldThrowSessionAccessDeniedException() {
        // Arrange
        Long sessionId = 100L;

        User otherUser = new User();
        otherUser.setId(99L);
        otherUser.setEmail("other@example.com");

        Session otherUserSession = new Session();
        otherUserSession.setId(sessionId);
        otherUserSession.setUser(otherUser);

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(testUser));
        when(sessionService.findSessionById(sessionId)).thenReturn(otherUserSession);

        // Act & Assert
        SessionAccessDeniedException exception = assertThrows(
                SessionAccessDeniedException.class,
                () -> authService.logoutDevice(sessionId, "user@example.com")
        );

        assertEquals("You cannot access this session", exception.getMessage());
        verify(sessionService, never()).revokeSessionById(anyLong());
    }

    @Test
    @DisplayName("logoutDevice: Should throw InvalidCredentialsException when calling user is not found")
    void logoutDevice_WhenCallerUserNotFound_ShouldThrowInvalidCredentialsException() {
        // Arrange
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.logoutDevice(100L, "missing@example.com")
        );

        assertEquals("User not found", exception.getMessage());
        verify(sessionService, never()).findSessionById(anyLong());
    }

    // =========================================================================
    // logoutAllDevices() Tests
    // =========================================================================

    @Test
    @DisplayName("logoutAllDevices: Should revoke all sessions for valid user")
    void logoutAllDevices_WhenUserExists_ShouldRevokeAllSessions() {
        // Arrange
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(testUser));

        // Act
        LogoutResponse response = authService.logoutAllDevices("user@example.com");

        // Assert
        assertNotNull(response);
        assertEquals("Logged out from all devices", response.getMessage());
        verify(sessionService, times(1)).revokeAllSessions(testUser);
    }

    @Test
    @DisplayName("logoutAllDevices: Should throw InvalidCredentialsException when user not found")
    void logoutAllDevices_WhenUserNotFound_ShouldThrowInvalidCredentialsException() {
        // Arrange
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.logoutAllDevices("unknown@example.com")
        );

        assertEquals("User not found", exception.getMessage());
        verify(sessionService, never()).revokeAllSessions(any());
    }
}
