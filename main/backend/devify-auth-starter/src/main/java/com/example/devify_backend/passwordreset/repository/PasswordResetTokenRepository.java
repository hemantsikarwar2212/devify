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
}