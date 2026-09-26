package com.example.devify_backend.cleanup.service;

import com.example.devify_backend.passwordreset.repository.PasswordResetTokenRepository;
import com.example.devify_backend.session.repository.SessionRepository;
import com.example.devify_backend.verification.repository.EmailVerificationTokenRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TokenCleanupServiceTest {

    @Test
    @DisplayName("Cleanup: purgeExpiredTokens should delete expired records across all three tables and report counts")
    void purgeExpiredTokens_ShouldInvokeAllRepositoriesAndReturnStats() {
        SessionRepository sessionRepo = mock(SessionRepository.class);
        EmailVerificationTokenRepository verifyRepo = mock(EmailVerificationTokenRepository.class);
        PasswordResetTokenRepository resetRepo = mock(PasswordResetTokenRepository.class);

        when(sessionRepo.deleteExpiredSessions(any(LocalDateTime.class))).thenReturn(5);
        when(verifyRepo.deleteExpiredTokens(any(LocalDateTime.class))).thenReturn(3);
        when(resetRepo.deleteExpiredTokens(any(LocalDateTime.class))).thenReturn(2);

        TokenCleanupService service = new TokenCleanupService(sessionRepo, verifyRepo, resetRepo);
        TokenCleanupService.CleanupStats stats = service.purgeExpiredTokens();

        assertEquals(5, stats.deletedSessions());
        assertEquals(3, stats.deletedVerificationTokens());
        assertEquals(2, stats.deletedPasswordResetTokens());

        verify(sessionRepo, times(1)).deleteExpiredSessions(any(LocalDateTime.class));
        verify(verifyRepo, times(1)).deleteExpiredTokens(any(LocalDateTime.class));
        verify(resetRepo, times(1)).deleteExpiredTokens(any(LocalDateTime.class));
    }
}
