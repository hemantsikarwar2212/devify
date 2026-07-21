package com.example.devify_backend.mail.service;

import com.example.devify_backend.config.AppProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class MailServiceImpl implements MailService {

    private final JavaMailSender mailSender;
    private final AppProperties appProperties;

    public MailServiceImpl(JavaMailSender mailSender, AppProperties appProperties) {
        this.mailSender = mailSender;
        this.appProperties = appProperties;
    }

    @Override
    public void sendVerificationEmail(String to, String verificationLink) {
        String appName = appProperties.getName() != null ? appProperties.getName() : "Devify";
        String subject = "Verify your " + appName + " account";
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
            """.formatted(appName, verificationLink, appName);

        sendHtmlEmail(to, subject, htmlContent);
    }

    @Override
    public void sendPasswordResetEmail(String to, String resetLink) {
        String appName = appProperties.getName() != null ? appProperties.getName() : "Devify";
        String subject = "Reset your " + appName + " password";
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
                  <p>You requested a password reset for your %s account. Click the button below to choose a new password:</p>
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
            """.formatted(appName, resetLink, appName);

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
            throw new RuntimeException("Failed to send HTML email to " + to, e);
        }
    }
}
