package com.example.devify_backend.mail.service;

import com.example.devify_backend.config.AppProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender mailSender;
    private final AppProperties appProperties;

    public MailService(JavaMailSender mailSender, AppProperties appProperties) {
        this.mailSender = mailSender;
        this.appProperties = appProperties;
    }

    @Async
    public void sendVerificationEmail(String to, String verificationLink) {
        sendVerificationEmail(to, verificationLink, null);
    }

    @Async
    public void sendVerificationEmail(String to, String verificationLink, String otpCode) {
        String appName = appProperties.getName() != null ? appProperties.getName() : "Devify";
        String subject = "Verify your " + appName + " account";

        String otpSection = otpCode != null ? """
            <div style="background-color: #f0fdf4; border: 1px solid #bbf7d0; border-radius: 8px; padding: 20px; text-align: center; margin: 20px 0;">
              <div style="font-size: 12px; font-weight: 600; color: #166534; text-transform: uppercase; letter-spacing: 1.5px; margin-bottom: 6px;">Your 6-Digit Verification Code</div>
              <div style="font-size: 34px; font-weight: 800; letter-spacing: 8px; color: #15803d; font-family: monospace;">%s</div>
              <div style="font-size: 12px; color: #65a30d; margin-top: 6px;">Valid for 10 minutes</div>
            </div>
            <p style="text-align: center; font-size: 13px; color: #718096; margin: 15px 0;">— OR click below to verify instantly —</p>
            """.formatted(otpCode) : "";

        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
              <style>
                body { font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif; background-color: #f4f6f9; margin: 0; padding: 20px; }
                .container { max-width: 550px; background: #ffffff; margin: 0 auto; padding: 30px; border-radius: 8px; box-shadow: 0 4px 12px rgba(0,0,0,0.05); }
                .header { text-align: center; padding-bottom: 20px; border-bottom: 1px solid #eaeaea; }
                .header h2 { color: #2d3748; margin: 0; }
                .content { padding: 25px 0; color: #4a5568; line-height: 1.6; }
                .btn { display: inline-block; padding: 12px 24px; background-color: #4f46e5; color: #ffffff !important; text-decoration: none; border-radius: 6px; font-weight: bold; margin-top: 15px; }
                .footer { text-align: center; font-size: 12px; color: #a0aec0; margin-top: 25px; }
              </style>
            </head>
            <body>
              <div class="container">
                <div class="header">
                  <h2>Welcome to %s</h2>
                </div>
                <div class="content">
                  <p>Hello,</p>
                  <p>Thank you for signing up. Please verify your email address to complete setting up your account.</p>
                  %s
                  <p style="text-align: center;">
                    <a href="%s" class="btn">Verify Email Address</a>
                  </p>
                  <p>This link will expire in 24 hours.</p>
                </div>
                <div class="footer">
                  <p>&copy; %s. All rights reserved.</p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(appName, otpSection, verificationLink, appName);

        sendHtmlEmail(to, subject, htmlContent);
    }

    @Async
    public void sendPasswordResetEmail(String to, String resetLink) {
        sendPasswordResetEmail(to, resetLink, null);
    }

    @Async
    public void sendPasswordResetEmail(String to, String resetLink, String otpCode) {
        String appName = appProperties.getName() != null ? appProperties.getName() : "Devify";
        String subject = "Reset your " + appName + " password";

        String otpSection = otpCode != null ? """
            <div style="background-color: #fef2f2; border: 1px solid #fecaca; border-radius: 8px; padding: 20px; text-align: center; margin: 20px 0;">
              <div style="font-size: 12px; font-weight: 600; color: #991b1b; text-transform: uppercase; letter-spacing: 1.5px; margin-bottom: 6px;">Your 6-Digit Reset Code</div>
              <div style="font-size: 34px; font-weight: 800; letter-spacing: 8px; color: #dc2626; font-family: monospace;">%s</div>
              <div style="font-size: 12px; color: #ef4444; margin-top: 6px;">Valid for 10 minutes</div>
            </div>
            <p style="text-align: center; font-size: 13px; color: #718096; margin: 15px 0;">— OR click below to reset directly —</p>
            """.formatted(otpCode) : "";

        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
              <style>
                body { font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif; background-color: #f4f6f9; margin: 0; padding: 20px; }
                .container { max-width: 550px; background: #ffffff; margin: 0 auto; padding: 30px; border-radius: 8px; box-shadow: 0 4px 12px rgba(0,0,0,0.05); }
                .header { text-align: center; padding-bottom: 20px; border-bottom: 1px solid #eaeaea; }
                .header h2 { color: #2d3748; margin: 0; }
                .content { padding: 25px 0; color: #4a5568; line-height: 1.6; }
                .btn { display: inline-block; padding: 12px 24px; background-color: #e53e3e; color: #ffffff !important; text-decoration: none; border-radius: 6px; font-weight: bold; margin-top: 15px; }
                .footer { text-align: center; font-size: 12px; color: #a0aec0; margin-top: 25px; }
              </style>
            </head>
            <body>
              <div class="container">
                <div class="header">
                  <h2>Reset Password</h2>
                </div>
                <div class="content">
                  <p>Hello,</p>
                  <p>You requested a password reset for your %s account. %s</p>
                  %s
                  <p style="text-align: center;">
                    <a href="%s" class="btn">Reset Password</a>
                  </p>
                  <p>This link will expire in 15 minutes. If you didn't request this, please ignore this email.</p>
                </div>
                <div class="footer">
                  <p>&copy; %s. All rights reserved.</p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(appName, otpCode != null ? "Use the code or click the button below:" : "Click the button below to reset your password:", otpSection, resetLink, appName);

        sendHtmlEmail(to, subject, htmlContent);
    }

    private void sendHtmlEmail(String to, String subject, String htmlContent) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(appProperties.getMail().getFrom());
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            mailSender.send(message);
        } catch (MessagingException e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage(), e);
        }
    }
}