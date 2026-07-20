package com.example.devify_backend.verification.service;


import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.security.SecureRandom;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.verification.entity.EmailVerificationToken;
import com.example.devify_backend.verification.repository.EmailVerificationTokenRepository;
import org.springframework.transaction.annotation.Transactional;


import com.example.devify_backend.exception.verificationException.InvalidVerificationTokenException;
import com.example.devify_backend.exception.verificationException.VerificationTokenExpiredException;
import com.example.devify_backend.exception.verificationException.EmailAlreadyVerifiedException;
import java.util.Base64;
import com.example.devify_backend.exception.userException.UserNotFoundException;


import com.example.devify_backend.verification.dto.ResendVerificationRequest;
import com.example.devify_backend.verification.dto.ResendVerificationResponse;
import com.example.devify_backend.user.repository.UserRepository;

import java.util.*;

import com.example.devify_backend.mail.service.MailService;



@Service
public class VerificationService {

//Dependency injection 
private final EmailVerificationTokenRepository emailVerificationTokenRepository;
private final UserRepository userRepository;
private final MailService mailService;

//constructor 
public VerificationService(EmailVerificationTokenRepository emailVerificationTokenRepository,UserRepository userRepository,MailService mailService){
    this.emailVerificationTokenRepository = emailVerificationTokenRepository;
    this.userRepository = userRepository;
    this.mailService = mailService;
}

//method to create verification token
public EmailVerificationToken createVerificationToken(
        User user){

            LocalDateTime now = LocalDateTime.now();
             String rawToken = generateVerificationToken();
           
            //setting user

           
        EmailVerificationToken token =
                EmailVerificationToken.builder()
                        .user(user)
                        .token(rawToken)
                        .createdAt(now)
                        .expiresAt(now.plusHours(24))
                        .build();
           return emailVerificationTokenRepository.save(token);
        }


//method to generate random verification token
private String generateVerificationToken(){
    SecureRandom random = new SecureRandom();
    byte[] bytes = new byte[32];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder() .withoutPadding()
                .encodeToString(bytes);
}


//method to verify the token
@Transactional
public void verifyEmailToken(String token) {

    EmailVerificationToken emailVerificationToken = emailVerificationTokenRepository.findByToken(token)
    .orElseThrow(() -> new InvalidVerificationTokenException("Invalid  Verification Token"));

if (emailVerificationToken.isRevoked()) {
    throw new InvalidVerificationTokenException(
            "Verification token has been revoked.");
}


    if (emailVerificationToken.getVerifiedAt() != null) {
    throw new EmailAlreadyVerifiedException(
            "Email is already verified");
}

if (emailVerificationToken.getExpiresAt()
        .isBefore(LocalDateTime.now())) {

    throw new VerificationTokenExpiredException(
            "Verification token has expired");
}


User user = emailVerificationToken.getUser();
user.setEnabled(true);
user.setEmailVerified(true);
emailVerificationToken.setVerifiedAt(LocalDateTime.now());
// userRepository.save(user);
// emailVerificationTokenRepository.save(emailVerificationToken);


}

@Transactional
public ResendVerificationResponse resendVerificationEmail(
        ResendVerificationRequest request){
            User user = userRepository.findByEmail(request.email())
        .orElseThrow(() ->
                new UserNotFoundException("User not found"));

if (user.isEmailVerified()) {
    throw new EmailAlreadyVerifiedException(
            "Email is already verified.");
}

revokeActiveVerificationTokens(user);


EmailVerificationToken verificationToken =
        createVerificationToken(user);

        String verificationLink =
        "http://localhost:8080/auth/verify?token="
                + verificationToken.getToken();

mailService.sendVerificationEmail(
        user.getEmail(),
        verificationLink);

        return new ResendVerificationResponse(
            "Verification email sent successfully.");
        }


private void revokeActiveVerificationTokens(User user) {

    List<EmailVerificationToken> tokens =
            emailVerificationTokenRepository.findAllByUser(user);

    for (EmailVerificationToken token : tokens) {

        if (!token.isRevoked()
                && token.getVerifiedAt() == null) {

            token.setRevoked(true);
            token.setRevokedAt(LocalDateTime.now());
        }
    }
}



}

