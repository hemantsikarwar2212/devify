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

import com.example.devify_backend.user.repository.UserRepository;


@Service
public class VerificationService {

//Dependency injection 
private final EmailVerificationTokenRepository emailVerificationTokenRepository;
private final UserRepository userRepository;


//constructor 
public VerificationService(EmailVerificationTokenRepository emailVerificationTokenRepository,UserRepository userRepository){
    this.emailVerificationTokenRepository = emailVerificationTokenRepository;
    this.userRepository = userRepository;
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

}

