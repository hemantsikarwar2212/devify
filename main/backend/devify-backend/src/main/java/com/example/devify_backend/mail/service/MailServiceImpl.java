package com.example.devify_backend.mail.service;

import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import com.example.devify_backend.mail.service.MailService;
import org.springframework.mail.SimpleMailMessage;

@Service
public class MailServiceImpl implements MailService {

    private final JavaMailSender mailSender;

    public MailServiceImpl(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

  
@Override
public void sendVerificationEmail(
        String to,
        String verificationLink) {

    SimpleMailMessage message = new SimpleMailMessage();

    message.setFrom("hemant.sikarwar7300@gmail.com");
    message.setTo(to);
    message.setSubject("Verify your Devify account");

    message.setText(
        "Welcome to Devify!\n\n" +
        "Please verify your email by clicking the link below:\n\n" +
        verificationLink +
        "\n\nThis link will expire in 24 hours."
    );

    mailSender.send(message);
}



@Override
public void sendPasswordResetEmail(
        String to,
        String resetLink) {

    SimpleMailMessage message = new SimpleMailMessage();

    message.setFrom("hemant.sikarwar7300@gmail.com");
    message.setTo(to);
    message.setSubject("Reset your Devify account password");

    message.setText(
        "Reset your password:\n\n" +
        resetLink +
        "\n\nThis link will expire in 15 minutes."
    );

    mailSender.send(message);
}
}