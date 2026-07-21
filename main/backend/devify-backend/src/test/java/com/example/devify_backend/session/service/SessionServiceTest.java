package com.example.devify_backend.session.service;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.exception.sessionException.SessionExpiredException;
import com.example.devify_backend.exception.sessionException.SessionNotFoundException;
import com.example.devify_backend.exception.sessionException.SessionRevokedException;
import com.example.devify_backend.session.dto.SessionResponse;
import com.example.devify_backend.session.entity.Session;
import com.example.devify_backend.session.repository.SessionRepository;
import com.example.devify_backend.user.entity.User;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    @Mock
    private SessionRepository sessionRepository;

    @Spy
    private AppProperties appProperties = new AppProperties();

    @InjectMocks
    private SessionService sessionService;

    private User testUser;
    private Session testSession;

    @BeforeEach
    void setUp() {
        appProperties.getJwt().setRefreshExpiration(Duration.ofDays(7));

        testUser = new User();
        testUser.setId(1L);
        testUser.setEmail("user@example.com");

        testSession = new Session();
        testSession.setId(10L);
        testSession.setUser(testUser);
        testSession.setRefreshToken("mock-uuid-refresh-token");
        testSession.setCreatedAt(LocalDateTime.now().minusHours(1));
        testSession.setExpiresAt(LocalDateTime.now().plusDays(7));
        testSession.setRevoked(false);
    }

    // =========================================================================
    // createSession() Tests
    // =========================================================================

    @Test
    @DisplayName("createSession: Should create and save new active session with expiration")
    void createSession_WhenUserProvided_ShouldCreateAndSaveSession() {
        // Arrange
        when(sessionRepository.save(any(Session.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Session created = sessionService.createSession(testUser);

        // Assert
        assertNotNull(created);
        assertEquals(testUser, created.getUser());
        assertNotNull(created.getRefreshToken());
        assertNotNull(created.getCreatedAt());
        assertNotNull(created.getExpiresAt());
        assertFalse(created.isRevoked());
        assertTrue(created.getExpiresAt().isAfter(created.getCreatedAt()));
        verify(sessionRepository, times(1)).save(any(Session.class));
    }

    // =========================================================================
    // validateSession() Tests
    // =========================================================================

    @Test
    @DisplayName("validateSession: Should return session when refresh token is active and valid")
    void validateSession_WhenTokenIsValid_ShouldReturnSession() {
        // Arrange
        when(sessionRepository.findByRefreshToken("mock-uuid-refresh-token"))
                .thenReturn(Optional.of(testSession));

        // Act
        Session result = sessionService.validateSession("mock-uuid-refresh-token");

        // Assert
        assertNotNull(result);
        assertEquals("mock-uuid-refresh-token", result.getRefreshToken());
        verify(sessionRepository, times(1)).findByRefreshToken("mock-uuid-refresh-token");
    }

    @Test
    @DisplayName("validateSession: Should throw SessionNotFoundException when token does not exist")
    void validateSession_WhenTokenNotFound_ShouldThrowSessionNotFoundException() {
        // Arrange
        when(sessionRepository.findByRefreshToken("nonexistent-token"))
                .thenReturn(Optional.empty());

        // Act & Assert
        SessionNotFoundException exception = assertThrows(
                SessionNotFoundException.class,
                () -> sessionService.validateSession("nonexistent-token")
        );

        assertEquals("Session not found", exception.getMessage());
    }

    @Test
    @DisplayName("validateSession: Should throw SessionRevokedException when session is revoked")
    void validateSession_WhenSessionRevoked_ShouldThrowSessionRevokedException() {
        // Arrange
        testSession.setRevoked(true);
        when(sessionRepository.findByRefreshToken("mock-uuid-refresh-token"))
                .thenReturn(Optional.of(testSession));

        // Act & Assert
        SessionRevokedException exception = assertThrows(
                SessionRevokedException.class,
                () -> sessionService.validateSession("mock-uuid-refresh-token")
        );

        assertEquals("Session revoked", exception.getMessage());
    }

    @Test
    @DisplayName("validateSession: Should throw SessionExpiredException when session has passed expiration date")
    void validateSession_WhenSessionExpired_ShouldThrowSessionExpiredException() {
        // Arrange
        testSession.setExpiresAt(LocalDateTime.now().minusMinutes(5));
        when(sessionRepository.findByRefreshToken("mock-uuid-refresh-token"))
                .thenReturn(Optional.of(testSession));

        // Act & Assert
        SessionExpiredException exception = assertThrows(
                SessionExpiredException.class,
                () -> sessionService.validateSession("mock-uuid-refresh-token")
        );

        assertEquals("Session expired", exception.getMessage());
    }

    // =========================================================================
    // revokeSession() Tests
    // =========================================================================

    @Test
    @DisplayName("revokeSession: Should mark valid session as revoked and save")
    void revokeSession_WhenTokenIsValid_ShouldMarkRevokedAndSave() {
        // Arrange
        when(sessionRepository.findByRefreshToken("mock-uuid-refresh-token"))
                .thenReturn(Optional.of(testSession));
        when(sessionRepository.save(any(Session.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        sessionService.revokeSession("mock-uuid-refresh-token");

        // Assert
        assertTrue(testSession.isRevoked());
        verify(sessionRepository, times(1)).save(testSession);
    }

    // =========================================================================
    // getUserSessions() Tests
    // =========================================================================

    @Test
    @DisplayName("getUserSessions: Should return mapped SessionResponse list for user")
    void getUserSessions_WhenUserHasSessions_ShouldReturnMappedResponses() {
        // Arrange
        when(sessionRepository.findAllByUser(testUser)).thenReturn(List.of(testSession));

        // Act
        List<SessionResponse> responses = sessionService.getUserSessions(testUser);

        // Assert
        assertNotNull(responses);
        assertEquals(1, responses.size());
        assertEquals(testSession.getId(), responses.get(0).getId());
        assertEquals(testSession.getCreatedAt().toString(), responses.get(0).getCreatedAt());
        assertEquals(testSession.getExpiresAt().toString(), responses.get(0).getExpiresAt());
        assertFalse(responses.get(0).isRevoked());
    }

    // =========================================================================
    // revokeAllSessions() Tests
    // =========================================================================

    @Test
    @DisplayName("revokeAllSessions: Should set revoked to true for all active sessions of user")
    void revokeAllSessions_WhenUserHasSessions_ShouldRevokeUnrevokedSessions() {
        // Arrange
        Session session1 = new Session(10L, testUser, "token1", LocalDateTime.now(), LocalDateTime.now().plusDays(1), false);
        Session session2 = new Session(11L, testUser, "token2", LocalDateTime.now(), LocalDateTime.now().plusDays(1), true);

        when(sessionRepository.findAllByUser(testUser)).thenReturn(List.of(session1, session2));

        // Act
        sessionService.revokeAllSessions(testUser);

        // Assert
        assertTrue(session1.isRevoked());
        assertTrue(session2.isRevoked());
        verify(sessionRepository, times(1)).findAllByUser(testUser);
    }

    // =========================================================================
    // findSessionById() Tests
    // =========================================================================

    @Test
    @DisplayName("findSessionById: Should return session when ID exists")
    void findSessionById_WhenSessionExists_ShouldReturnSession() {
        // Arrange
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(testSession));

        // Act
        Session result = sessionService.findSessionById(10L);

        // Assert
        assertNotNull(result);
        assertEquals(10L, result.getId());
    }

    @Test
    @DisplayName("findSessionById: Should throw SessionNotFoundException when ID does not exist")
    void findSessionById_WhenSessionNotFound_ShouldThrowSessionNotFoundException() {
        // Arrange
        when(sessionRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        SessionNotFoundException exception = assertThrows(
                SessionNotFoundException.class,
                () -> sessionService.findSessionById(99L)
        );

        assertEquals("Session not found", exception.getMessage());
    }

    // =========================================================================
    // revokeSessionById() Tests
    // =========================================================================

    @Test
    @DisplayName("revokeSessionById: Should find session by ID and set revoked to true")
    void revokeSessionById_WhenSessionExists_ShouldMarkRevokedAndSave() {
        // Arrange
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(testSession));
        when(sessionRepository.save(any(Session.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        sessionService.revokeSessionById(10L);

        // Assert
        assertTrue(testSession.isRevoked());
        verify(sessionRepository, times(1)).save(testSession);
    }
}
