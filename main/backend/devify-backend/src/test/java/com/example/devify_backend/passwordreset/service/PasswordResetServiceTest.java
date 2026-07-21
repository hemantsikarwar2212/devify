package com.example.devify_backend.passwordreset.service;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.passwordreset.dto.ForgotPasswordRequest;
import com.example.devify_backend.passwordreset.dto.ForgotPasswordResponse;
import com.example.devify_backend.passwordreset.entity.PasswordResetToken;
import com.example.devify_backend.passwordreset.repository.PasswordResetTokenRepository;
import com.example.devify_backend.security.util.TokenGenerator;
import com.example.devify_backend.session.service.SessionService;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Duration;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private PasswordResetTokenRepository resetTokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MailService mailService;

    @Mock
    private SessionService sessionService;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private TokenGenerator tokenGenerator;

    @Spy
    private AppProperties appProperties = new AppProperties();

    @InjectMocks
    private PasswordResetService passwordResetService;

    @BeforeEach
    void setUp() {
        appProperties.setBaseUrl("http://localhost:8080");
        appProperties.getPasswordReset().setExpiration(Duration.ofMinutes(15));
    }

    @Test
    void forgotPassword_WhenUserExists_ShouldGenerateTokenAndSendEmail() {
        User user = new User();
        user.setEmail("user@example.com");

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(resetTokenRepository.findAllByUser(user)).thenReturn(Collections.emptyList());
        when(tokenGenerator.generateToken()).thenReturn("mock-reset-token");
        when(resetTokenRepository.save(any(PasswordResetToken.class))).thenAnswer(i -> i.getArgument(0));

        ForgotPasswordResponse response = passwordResetService.forgotPassword(new ForgotPasswordRequest("user@example.com"));

        assertNotNull(response);
        verify(mailService, times(1)).sendPasswordResetEmail(eq("user@example.com"), contains("mock-reset-token"));
    }
}
