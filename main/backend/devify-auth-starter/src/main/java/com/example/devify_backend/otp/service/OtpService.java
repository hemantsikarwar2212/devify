package com.example.devify_backend.otp.service;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.exception.passwordResetException.*;
import com.example.devify_backend.exception.userException.UserNotFoundException;
import com.example.devify_backend.exception.verificationException.*;
import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.otp.dto.OtpResponse;
import com.example.devify_backend.otp.dto.ResetPasswordOtpRequest;
import com.example.devify_backend.passwordreset.entity.PasswordResetToken;
import com.example.devify_backend.passwordreset.repository.PasswordResetTokenRepository;
import com.example.devify_backend.security.SecurityConstants;
import com.example.devify_backend.security.util.TokenGenerator;
import com.example.devify_backend.session.service.SessionService;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.repository.UserRepository;
import com.example.devify_backend.verification.entity.EmailVerificationToken;
import com.example.devify_backend.verification.repository.EmailVerificationTokenRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class OtpService {

    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository verificationTokenRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final MailService mailService;
    private final SessionService sessionService;
    private final BCryptPasswordEncoder passwordEncoder;
    private final TokenGenerator tokenGenerator;
    private final AppProperties appProperties;

    public OtpService(UserRepository userRepository,
                      EmailVerificationTokenRepository verificationTokenRepository,
                      PasswordResetTokenRepository resetTokenRepository,
                      MailService mailService,
                      SessionService sessionService,
                      BCryptPasswordEncoder passwordEncoder,
                      TokenGenerator tokenGenerator,
                      AppProperties appProperties) {
        this.userRepository = userRepository;
        this.verificationTokenRepository = verificationTokenRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.mailService = mailService;
        this.sessionService = sessionService;
        this.passwordEncoder = passwordEncoder;
        this.tokenGenerator = tokenGenerator;
        this.appProperties = appProperties;
    }

    @Transactional
    public OtpResponse verifyEmailOtp(String email, String rawOtp) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidVerificationTokenException("Invalid verification request."));

        if (user.isEmailVerified()) {
            throw new EmailAlreadyVerifiedException("Email is already verified");
        }

        EmailVerificationToken token = verificationTokenRepository
                .findTopByUserAndRevokedFalseOrderByCreatedAtDesc(user)
                .orElseThrow(() -> new InvalidVerificationTokenException("No active verification code found."));

        if (token.getVerifiedAt() != null) {
            throw new EmailAlreadyVerifiedException("Email is already verified");
        }

        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new VerificationTokenExpiredException("Verification code has expired");
        }

        if (token.getOtpAttempts() >= 5) {
            token.setRevoked(true);
            token.setRevokedAt(LocalDateTime.now());
            verificationTokenRepository.save(token);
            throw new InvalidVerificationTokenException("Too many incorrect attempts. Please request a new code.");
        }

        String hashedInput = tokenGenerator.hashOtp(rawOtp);
        if (!hashedInput.equals(token.getOtp())) {
            token.setOtpAttempts(token.getOtpAttempts() + 1);
            verificationTokenRepository.save(token);
            throw new InvalidVerificationTokenException("Invalid verification code.");
        }

        user.setEnabled(true);
        user.setEmailVerified(true);
        token.setVerifiedAt(LocalDateTime.now());
        token.setRevoked(true);
        token.setRevokedAt(LocalDateTime.now());

        userRepository.save(user);
        verificationTokenRepository.save(token);

        return new OtpResponse("Email verified successfully.");
    }

    @Transactional
    public OtpResponse resendVerificationOtp(String email) {
        Optional<User> optionalUser = userRepository.findByEmail(email);
        if (optionalUser.isEmpty()) {
            return new OtpResponse("If an account exists with that email, a verification code has been sent.");
        }

        User user = optionalUser.get();
        if (user.isEmailVerified()) {
            throw new EmailAlreadyVerifiedException("Email is already verified.");
        }

        // Revoke active verification tokens
        List<EmailVerificationToken> activeTokens = verificationTokenRepository.findAllByUser(user);
        for (EmailVerificationToken t : activeTokens) {
            if (!t.isRevoked() && t.getVerifiedAt() == null) {
                t.setRevoked(true);
                t.setRevokedAt(LocalDateTime.now());
            }
        }
        verificationTokenRepository.saveAll(activeTokens);

        // Generate new token & OTP
        String rawToken = tokenGenerator.generateToken();
        String rawOtp = tokenGenerator.generateOtp();
        LocalDateTime now = LocalDateTime.now();

        EmailVerificationToken newToken = EmailVerificationToken.builder()
                .user(user)
                .token(rawToken)
                .otp(tokenGenerator.hashOtp(rawOtp))
                .createdAt(now)
                .expiresAt(now.plus(appProperties.getVerification().getExpiration()))
                .build();
        verificationTokenRepository.save(newToken);

        String verificationLink = appProperties.getBaseUrl() + SecurityConstants.VERIFY_EMAIL_ENDPOINT + rawToken;
        mailService.sendVerificationEmail(user.getEmail(), verificationLink, rawOtp);

        return new OtpResponse("If an account exists with that email, a verification code has been sent.");
    }

    @Transactional
    public OtpResponse resetPasswordWithOtp(ResetPasswordOtpRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new InvalidPasswordResetTokenException("Invalid reset request."));

        PasswordResetToken token = resetTokenRepository
                .findTopByUserAndRevokedFalseOrderByCreatedAtDesc(user)
                .orElseThrow(() -> new InvalidPasswordResetTokenException("No active password reset code found."));

        if (token.getUsedAt() != null) {
            throw new PasswordResetTokenUsedException("Password reset code has already been used.");
        }

        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new PasswordResetTokenExpiredException("Password reset code has expired.");
        }

        if (token.getOtpAttempts() >= 5) {
            token.setRevoked(true);
            token.setRevokedAt(LocalDateTime.now());
            resetTokenRepository.save(token);
            throw new InvalidPasswordResetTokenException("Too many incorrect attempts. Please request a new code.");
        }

        String hashedInput = tokenGenerator.hashOtp(request.otp());
        if (!hashedInput.equals(token.getOtp())) {
            token.setOtpAttempts(token.getOtpAttempts() + 1);
            resetTokenRepository.save(token);
            throw new InvalidPasswordResetTokenException("Invalid password reset code.");
        }

        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new SamePasswordException("New password must be different from the current password.");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        sessionService.revokeAllSessions(user);

        LocalDateTime now = LocalDateTime.now();
        token.setUsedAt(now);
        token.setRevoked(true);
        token.setRevokedAt(now);

        userRepository.save(user);
        resetTokenRepository.save(token);

        return new OtpResponse("Password reset successfully.");
    }
}
