package com.example.devify_backend.cleanup.service;

import com.example.devify_backend.passwordreset.repository.PasswordResetTokenRepository;
import com.example.devify_backend.session.repository.SessionRepository;
import com.example.devify_backend.verification.repository.EmailVerificationTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// ponytail: single scheduled query across all 3 token tables, batch delete with limit if millions of records
@Service
@ConditionalOnProperty(prefix = "devify.cleanup", name = "enabled", havingValue = "true", matchIfMissing = true)
public class TokenCleanupService {

    private static final Logger log = LoggerFactory.getLogger(TokenCleanupService.class);

    private final SessionRepository sessionRepository;
    private final EmailVerificationTokenRepository verificationTokenRepository;
    private final PasswordResetTokenRepository resetTokenRepository;

    public TokenCleanupService(
            SessionRepository sessionRepository,
            EmailVerificationTokenRepository verificationTokenRepository,
            PasswordResetTokenRepository resetTokenRepository) {
        this.sessionRepository = sessionRepository;
        this.verificationTokenRepository = verificationTokenRepository;
        this.resetTokenRepository = resetTokenRepository;
    }

    @Scheduled(cron = "${devify.cleanup.cron:0 0 3 * * ?}")
    @Transactional
    public CleanupStats purgeExpiredTokens() {
        LocalDateTime now = LocalDateTime.now();
        int deletedSessions = sessionRepository.deleteExpiredSessions(now);
        int deletedVerification = verificationTokenRepository.deleteExpiredTokens(now);
        int deletedPasswordReset = resetTokenRepository.deleteExpiredTokens(now);

        if (deletedSessions > 0 || deletedVerification > 0 || deletedPasswordReset > 0) {
            log.info("devify.cleanup: Purged expired records: {} sessions, {} verification tokens, {} reset tokens",
                    deletedSessions, deletedVerification, deletedPasswordReset);
        }
        return new CleanupStats(deletedSessions, deletedVerification, deletedPasswordReset);
    }

    public record CleanupStats(int deletedSessions, int deletedVerificationTokens, int deletedPasswordResetTokens) {}
}
