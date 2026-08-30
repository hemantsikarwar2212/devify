package com.example.devify_backend.verification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;
import com.example.devify_backend.verification.entity.EmailVerificationToken;

import com.example.devify_backend.user.entity.User;

import java.util.List;

@Repository
public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, UUID> {
    Optional<EmailVerificationToken> findByToken(String token);


    List<EmailVerificationToken> findAllByUser(User user);
}
