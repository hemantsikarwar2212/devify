package com.example.devify_backend.security;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private AppProperties appProperties;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getJwt().setSecret("testSecretKey123456789012345678901234567890");
        appProperties.getJwt().setIssuer("DevifyTest");
        appProperties.getJwt().setAccessExpiration(Duration.ofMinutes(15));

        jwtService = new JwtService(appProperties);
    }

    @Test
    void generateToken_ShouldReturnValidToken() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setRole(Role.USER);

        String token = jwtService.generateToken(user);

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertEquals("user@example.com", jwtService.extractEmail(token));
        assertTrue(jwtService.isTokenValid(token, "user@example.com"));
        assertFalse(jwtService.isTokenValid(token, "other@example.com"));
    }
}
