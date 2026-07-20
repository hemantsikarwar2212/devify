package com.example.devify_backend.mail.service;

public interface MailService {
    void sendVerificationEmail(
        String to,String verificationLink
    );

    void sendPasswordResetEmail(
        String to,
        String resetLink);
}