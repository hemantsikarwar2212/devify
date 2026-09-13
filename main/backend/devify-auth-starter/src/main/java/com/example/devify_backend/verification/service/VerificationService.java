package com.example.devify_backend.verification.service;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.security.SecurityConstants;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.verification.entity.EmailVerificationToken;
import com.example.devify_backend.verification.repository.EmailVerificationTokenRepository;
import org.springframework.transaction.annotation.Transactional;

import com.example.devify_backend.exception.verificationException.InvalidVerificationTokenException;
import com.example.devify_backend.exception.verificationException.VerificationTokenExpiredException;
import com.example.devify_backend.exception.verificationException.EmailAlreadyVerifiedException;
import com.example.devify_backend.exception.userException.UserNotFoundException;

import com.example.devify_backend.verification.dto.ResendVerificationRequest;
import com.example.devify_backend.verification.dto.ResendVerificationResponse;
import com.example.devify_backend.user.repository.UserRepository;

import java.util.*;

import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.security.util.TokenGenerator;

@Service
public class VerificationService {

    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final UserRepository userRepository;
    private final MailService mailService;
    private final TokenGenerator tokenGenerator;
    private final AppProperties appProperties;

    public VerificationService(EmailVerificationTokenRepository emailVerificationTokenRepository,
                               UserRepository userRepository,
                               MailService mailService,
                               TokenGenerator tokenGenerator,
                               AppProperties appProperties){
        this.emailVerificationTokenRepository = emailVerificationTokenRepository;
        this.userRepository = userRepository;
        this.mailService = mailService;
        this.tokenGenerator = tokenGenerator;
        this.appProperties = appProperties;
    }

    public EmailVerificationToken createVerificationToken(User user){
        LocalDateTime now = LocalDateTime.now();
        String rawToken = tokenGenerator.generateToken();
        String rawOtp = tokenGenerator.generateOtp();
       
        EmailVerificationToken token =
                EmailVerificationToken.builder()
                        .user(user)
                        .token(rawToken)
                        .otp(tokenGenerator.hashOtp(rawOtp))
                        .otpAttempts(0)
                        .createdAt(now)
                        .expiresAt(now.plus(appProperties.getVerification().getExpiration()))
                        .build();
        token.setRawOtp(rawOtp);
        EmailVerificationToken savedToken = emailVerificationTokenRepository.save(token);
        savedToken.setRawOtp(rawOtp);
        return savedToken;
    }

    @Transactional
    public void verifyEmailToken(String token) {
        EmailVerificationToken emailVerificationToken = emailVerificationTokenRepository.findByToken(token)
            .orElseThrow(() -> new InvalidVerificationTokenException("Invalid Verification Token"));

        if (emailVerificationToken.isRevoked()) {
            throw new InvalidVerificationTokenException("Verification token has been revoked.");
        }

        if (emailVerificationToken.getVerifiedAt() != null) {
            throw new EmailAlreadyVerifiedException("Email is already verified");
        }

        if (emailVerificationToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new VerificationTokenExpiredException("Verification token has expired");
        }

        User user = emailVerificationToken.getUser();
        user.setEnabled(true);
        user.setEmailVerified(true);
        emailVerificationToken.setVerifiedAt(LocalDateTime.now());
    }

    @Transactional
    public ResendVerificationResponse resendVerificationEmail(ResendVerificationRequest request){
        Optional<User> optionalUser = userRepository.findByEmail(request.email());

        if (optionalUser.isEmpty()) {
            return new ResendVerificationResponse("If an account exists with that email, a verification email has been sent.");
        }

        User user = optionalUser.get();

        if (user.isEmailVerified()) {
            throw new EmailAlreadyVerifiedException("Email is already verified.");
        }

        revokeActiveVerificationTokens(user);

        EmailVerificationToken verificationToken = createVerificationToken(user);

        String verificationLink = appProperties.getBaseUrl() + SecurityConstants.VERIFY_EMAIL_ENDPOINT + verificationToken.getToken();

        mailService.sendVerificationEmail(
                user.getEmail(),
                verificationLink,
                verificationToken.getRawOtp());

        return new ResendVerificationResponse("If an account exists with that email, a verification email has been sent.");
    }


    private void revokeActiveVerificationTokens(User user) {
        List<EmailVerificationToken> tokens = emailVerificationTokenRepository.findAllByUser(user);

        for (EmailVerificationToken token : tokens) {
            if (!token.isRevoked() && token.getVerifiedAt() == null) {
                token.setRevoked(true);
                token.setRevokedAt(LocalDateTime.now());
            }
        }
    }
}


