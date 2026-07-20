package com.example.devify_backend.passwordreset.service;

import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.passwordreset.repository.PasswordResetTokenRepository;
import com.example.devify_backend.session.service.SessionService;
import com.example.devify_backend.user.repository.UserRepository;
import org.springframework.stereotype.Service;


import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import com.example.devify_backend.user.entity.User;

import com.example.devify_backend.passwordreset.dto.ForgotPasswordRequest;
import com.example.devify_backend.passwordreset.dto.ForgotPasswordResponse;
import com.example.devify_backend.passwordreset.dto.ResetPasswordRequest;
import com.example.devify_backend.passwordreset.dto.ResetPasswordResponse;
import com.example.devify_backend.exception.passwordResetException.InvalidPasswordResetTokenException;
import com.example.devify_backend.exception.passwordResetException.PasswordResetTokenExpiredException;
import com.example.devify_backend.exception.passwordResetException.PasswordResetTokenRevokedException;
import com.example.devify_backend.exception.passwordResetException.PasswordResetTokenUsedException;
import com.example.devify_backend.passwordreset.entity.PasswordResetToken;

import java.time.LocalDateTime;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;






@Service
public class PasswordResetService {

    private static final String RESET_PASSWORD_URL = "http://localhost:8080/auth/reset-password?token=";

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
public ForgotPasswordResponse forgotPassword(
        ForgotPasswordRequest request) {

    Optional<User> optionalUser =
            userRepository.findByEmail(request.email());

    if (optionalUser.isEmpty()) {
        return new ForgotPasswordResponse(
                "If an account with that email exists, a password reset email has been sent.");
    }

    User user = optionalUser.get();

   revokeActiveResetTokens(user);

PasswordResetToken resetToken = createResetToken(user);

sendPasswordResetEmail(user, resetToken);

return new ForgotPasswordResponse(
        "If an account with that email exists, a password reset email has been sent.");



}


@Transactional
public ResetPasswordResponse resetPassword(
        ResetPasswordRequest request) {

    PasswordResetToken token = validateResetToken(request.token());

    User user = token.getUser();

    // We'll implement the remaining steps one by one
    

    return new ResetPasswordResponse(
            "Password reset successfully.");
}

// validate the reset token
private PasswordResetToken validateResetToken(String tokenValue) {

    PasswordResetToken token = passwordResetTokenRepository
            .findByToken(tokenValue)
            .orElseThrow(() ->
                    new InvalidPasswordResetTokenException(
                            "Invalid password reset token."));

    if (token.isRevoked()) {
        throw new PasswordResetTokenRevokedException(
                "Password reset token has been revoked.");
    }

    if (token.getUsedAt() != null) {
        throw new PasswordResetTokenUsedException(
                "Password reset token has already been used.");
    }

    if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
        throw new PasswordResetTokenExpiredException(
                "Password reset token has expired.");
    }

    return token;
}


//private method to send password reset email
    private void sendPasswordResetEmail(
        User user,
        PasswordResetToken resetToken) {

    String resetLink =
            RESET_PASSWORD_URL
                    + resetToken.getToken();

    mailService.sendPasswordResetEmail(
            user.getEmail(),
            resetLink);
}



//private method to create reset token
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


//private method to generate reset token
private String generateResetToken() {

    SecureRandom random = new SecureRandom();

    byte[] bytes = new byte[32];

    random.nextBytes(bytes);

    return Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(bytes);
}




//private method to revoke active reset tokens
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