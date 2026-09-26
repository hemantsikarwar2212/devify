package com.example.devify_backend.passwordreset.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.example.devify_backend.passwordreset.entity.PasswordResetToken;
import com.example.devify_backend.user.entity.User;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {
    Optional<PasswordResetToken> findByToken(String token);
    List<PasswordResetToken> findAllByUser(User user);
    Optional<PasswordResetToken> findTopByUserAndRevokedFalseOrderByCreatedAtDesc(User user);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM PasswordResetToken t WHERE t.expiresAt < :cutoff")
    int deleteExpiredTokens(@org.springframework.data.repository.query.Param("cutoff") java.time.LocalDateTime cutoff);
}