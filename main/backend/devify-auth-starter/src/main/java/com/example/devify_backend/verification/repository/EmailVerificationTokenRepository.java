package com.example.devify_backend.verification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;
import java.util.List;
import com.example.devify_backend.verification.entity.EmailVerificationToken;
import com.example.devify_backend.user.entity.User;

@Repository
public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, UUID> {
    Optional<EmailVerificationToken> findByToken(String token);
    List<EmailVerificationToken> findAllByUser(User user);
    Optional<EmailVerificationToken> findTopByUserAndRevokedFalseOrderByCreatedAtDesc(User user);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM EmailVerificationToken t WHERE t.expiresAt < :cutoff")
    int deleteExpiredTokens(@org.springframework.data.repository.query.Param("cutoff") java.time.LocalDateTime cutoff);
}
