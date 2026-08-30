package com.example.devify_backend.passwordreset.service;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.passwordreset.repository.PasswordResetTokenRepository;
import com.example.devify_backend.security.SecurityConstants;
import com.example.devify_backend.security.util.TokenGenerator;
import com.example.devify_backend.session.service.SessionService;
import com.example.devify_backend.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import com.example.devify_backend.exception.passwordResetException.SamePasswordException;

@Service
public class PasswordResetService {

    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserRepository userRepository;
    private final MailService mailService;
    private final SessionService sessionService;
    private final BCryptPasswordEncoder passwordEncoder;
    private final TokenGenerator tokenGenerator;
    private final AppProperties appProperties;

    public PasswordResetService(
            PasswordResetTokenRepository passwordResetTokenRepository,
            UserRepository userRepository,
            MailService mailService,
            SessionService sessionService,
            BCryptPasswordEncoder passwordEncoder,
            TokenGenerator tokenGenerator,
            AppProperties appProperties) {

        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.userRepository = userRepository;
        this.mailService = mailService;
        this.sessionService = sessionService;
        this.passwordEncoder = passwordEncoder;
        this.tokenGenerator = tokenGenerator;
        this.appProperties = appProperties;
    }

    @Transactional
    public ForgotPasswordResponse forgotPassword(ForgotPasswordRequest request) {
        Optional<User> optionalUser = userRepository.findByEmail(request.email());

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
    public ResetPasswordResponse resetPassword(ResetPasswordRequest request) {
        PasswordResetToken token = validateResetToken(request.token());
        User user = token.getUser();

        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new SamePasswordException(
                    "New password must be different from the current password.");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        sessionService.revokeAllSessions(user);

        LocalDateTime now = LocalDateTime.now();
        token.setUsedAt(now);
        token.setRevoked(true);
        token.setRevokedAt(now);

        return new ResetPasswordResponse("Password reset successfully.");
    }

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

    private void sendPasswordResetEmail(User user, PasswordResetToken resetToken) {
        String resetLink = appProperties.getBaseUrl() + SecurityConstants.RESET_PASSWORD_ENDPOINT + resetToken.getToken();
        mailService.sendPasswordResetEmail(user.getEmail(), resetLink);
    }

    private PasswordResetToken createResetToken(User user) {
        LocalDateTime now = LocalDateTime.now();

        PasswordResetToken token =
                PasswordResetToken.builder()
                        .user(user)
                        .token(tokenGenerator.generateToken())
                        .createdAt(now)
                        .expiresAt(now.plus(appProperties.getPasswordReset().getExpiration()))
                        .build();

        return passwordResetTokenRepository.save(token);
    }


    private void revokeActiveResetTokens(User user) {
        List<PasswordResetToken> tokens = passwordResetTokenRepository.findAllByUser(user);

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