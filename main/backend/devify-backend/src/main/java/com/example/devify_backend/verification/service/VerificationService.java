package com.example.devify_backend.verification.service;


import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.security.SecureRandom;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.verification.entity.EmailVerificationToken;
import com.example.devify_backend.verification.repository.EmailVerificationTokenRepository;

import java.util.Base64;


@Service
public class VerificationService {

//Dependency injection 
private final EmailVerificationTokenRepository repository;


//constructor 
public VerificationService(EmailVerificationTokenRepository repository){
    this.repository = repository;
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
           return repository.save(token);
        }


//method to generate random verification token
private String generateVerificationToken(){
    SecureRandom random = new SecureRandom();
    byte[] bytes = new byte[32];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder() .withoutPadding()
                .encodeToString(bytes);
}
}

