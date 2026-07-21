package com.example.devify_backend.verification.service;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.security.util.TokenGenerator;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.repository.UserRepository;
import com.example.devify_backend.verification.entity.EmailVerificationToken;
import com.example.devify_backend.verification.repository.EmailVerificationTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTest {

    @Mock
    private EmailVerificationTokenRepository tokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MailService mailService;

    @Mock
    private TokenGenerator tokenGenerator;

    @Spy
    private AppProperties appProperties = new AppProperties();

    @InjectMocks
    private VerificationService verificationService;

    @BeforeEach
    void setUp() {
        appProperties.setBaseUrl("http://localhost:8080");
        appProperties.getVerification().setExpiration(Duration.ofHours(24));
    }

    @Test
    void createVerificationToken_ShouldCreateAndSaveToken() {
        User user = new User();
        user.setEmail("test@example.com");

        when(tokenGenerator.generateToken()).thenReturn("mock-raw-token");
        when(tokenRepository.save(any(EmailVerificationToken.class))).thenAnswer(i -> i.getArgument(0));

        EmailVerificationToken token = verificationService.createVerificationToken(user);

        assertNotNull(token);
        assertEquals("mock-raw-token", token.getToken());
        assertEquals(user, token.getUser());
        verify(tokenRepository, times(1)).save(any(EmailVerificationToken.class));
    }
}
