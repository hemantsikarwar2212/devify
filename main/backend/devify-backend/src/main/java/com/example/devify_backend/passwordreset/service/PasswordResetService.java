package com.example.devify_backend.passwordreset.service;

import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.passwordreset.repository.PasswordResetTokenRepository;
import com.example.devify_backend.session.service.SessionService;
import com.example.devify_backend.user.repository.UserRepository;
import org.springframework.stereotype.Service;


import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import com.example.devify_backend.user.entity.User;

import com.example.devify_backend.passwordreset.dto.ForgetPasswordRequest;
import com.example.devify_backend.passwordreset.dto.ForgetPasswordResponse;



import com.example.devify_backend.passwordreset.entity.PasswordResetToken;

import java.time.LocalDateTime;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

@Service
public class PasswordResetService {

    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserRepository userRepository;
    private final MailService mailService;
    private final SessionService sessionService;

    public PasswordResetService(
            PasswordResetTokenRepository passwordResetTokenRepository,
            UserRepository userRepository,
            MailService mailService,
            SessionService sessionService) {

        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.userRepository = userRepository;
        this.mailService = mailService;
        this.sessionService = sessionService;
    }
//

    @Transactional
public ForgetPasswordResponse forgotPassword(
        ForgetPasswordRequest request) {

    Optional<User> optionalUser =
            userRepository.findByEmail(request.email());

    if (optionalUser.isEmpty()) {
        return new ForgetPasswordResponse(
                "If an account with that email exists, a password reset email has been sent.");
    }

    User user = optionalUser.get();

    revokeActiveResetTokens(user);

    // Stop here for now
    PasswordResetToken resetToken = createResetToken(user);

    return new ForgetPasswordResponse(
            "If an account with that email exists, a password reset email has been sent.");
}





private PasswordResetToken createResetToken(User user) {

    LocalDateTime now = LocalDateTime.now();

    PasswordResetToken token =
            PasswordResetToken.builder()
                    .user(user)
                    .token(generateResetToken())
                    .createdAt(now)
                    .expiresAt(now.plusMinutes(15))
                    .build();

    return passwordResetTokenRepository.save(token);
}



private String generateResetToken() {

    SecureRandom random = new SecureRandom();

    byte[] bytes = new byte[32];

    random.nextBytes(bytes);

    return Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(bytes);
}





private void revokeActiveResetTokens(User user) {

    List<PasswordResetToken> tokens =
            passwordResetTokenRepository.findAllByUser(user);

    for (PasswordResetToken token : tokens) {

        if (!token.isRevoked()
                && token.getUsedAt() == null
                && token.getExpiresAt().isAfter(LocalDateTime.now())) {

            token.setRevoked(true);
            token.setRevokedAt(LocalDateTime.now());
        }
    }
}
}