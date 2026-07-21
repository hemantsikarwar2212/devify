package com.example.devify_backend.security;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.enums.Role;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private AppProperties appProperties;
    private User testUser;

    private final String validSecret = "superSecretKey123456789012345678901234567890";

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getJwt().setSecret(validSecret);
        appProperties.getJwt().setIssuer("DevifyTestIssuer");
        appProperties.getJwt().setAccessExpiration(Duration.ofMinutes(15));

        jwtService = new JwtService(appProperties);

        testUser = new User();
        testUser.setId(1L);
        testUser.setEmail("user@example.com");
        testUser.setRole(Role.USER);
    }

    @Test
    @DisplayName("generateToken & extractEmail: Should return valid signed token with correct subject email")
    void generateToken_ShouldReturnValidToken() {
        String token = jwtService.generateToken(testUser);

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertEquals("user@example.com", jwtService.extractEmail(token));
    }

    @Test
    @DisplayName("isTokenValid: Should return true when email matches subject in token")
    void isTokenValid_WhenEmailMatches_ShouldReturnTrue() {
        String token = jwtService.generateToken(testUser);

        assertTrue(jwtService.isTokenValid(token, "user@example.com"));
    }

    @Test
    @DisplayName("isTokenValid: Should return false when email does not match subject in token")
    void isTokenValid_WhenEmailMismatches_ShouldReturnFalse() {
        String token = jwtService.generateToken(testUser);

        assertFalse(jwtService.isTokenValid(token, "other@example.com"));
    }

    @Test
    @DisplayName("isTokenValid: Should throw ExpiredJwtException when token is expired")
    void isTokenValid_WhenTokenIsExpired_ShouldThrowExpiredJwtException() {
        appProperties.getJwt().setAccessExpiration(Duration.ofMillis(-1000));
        JwtService expiredJwtService = new JwtService(appProperties);

        String expiredToken = expiredJwtService.generateToken(testUser);

        assertThrows(
                ExpiredJwtException.class,
                () -> jwtService.isTokenValid(expiredToken, "user@example.com")
        );
    }

    @Test
    @DisplayName("extractEmail: Should throw SignatureException when token is signed with a different key")
    void extractEmail_WhenSignatureIsInvalid_ShouldThrowSignatureException() {
        String originalToken = jwtService.generateToken(testUser);

        AppProperties wrongKeyProperties = new AppProperties();
        wrongKeyProperties.getJwt().setSecret("differentSecretKey123456789012345678901234567890");
        wrongKeyProperties.getJwt().setAccessExpiration(Duration.ofMinutes(15));
        JwtService wrongKeyJwtService = new JwtService(wrongKeyProperties);

        assertThrows(
                SignatureException.class,
                () -> wrongKeyJwtService.extractEmail(originalToken)
        );
    }

    @Test
    @DisplayName("extractEmail: Should throw MalformedJwtException when token string is malformed")
    void extractEmail_WhenTokenIsMalformed_ShouldThrowMalformedJwtException() {
        String malformedToken = "not.a.valid.jwt.string";

        assertThrows(
                MalformedJwtException.class,
                () -> jwtService.extractEmail(malformedToken)
        );
    }

    @Test
    @DisplayName("validateSecretKey: Should throw IllegalStateException when secret is less than 32 bytes")
    void validateSecretKey_WhenSecretIsTooShort_ShouldThrowIllegalStateException() {
        appProperties.getJwt().setSecret("shortSecret");
        JwtService invalidJwtService = new JwtService(appProperties);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                invalidJwtService::validateSecretKey
        );

        assertEquals("JWT Secret must be defined and at least 256 bits (32 bytes) long.", exception.getMessage());
    }

    @Test
    @DisplayName("validateSecretKey: Should pass without throwing exception when secret is 32 bytes or longer")
    void validateSecretKey_WhenSecretIsValid_ShouldPass() {
        assertDoesNotThrow(() -> jwtService.validateSecretKey());
    }
}
