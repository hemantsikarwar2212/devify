package com.example.devify_backend.security;

import com.example.devify_backend.config.AppProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map; 

import com.example.devify_backend.user.entity.User;

@Service
public class JwtService {

  private final AppProperties appProperties;

  public JwtService(AppProperties appProperties) {
    this.appProperties = appProperties;
  }

  @jakarta.annotation.PostConstruct
  public void validateSecretKey() {
    String secret = appProperties.getJwt() != null ? appProperties.getJwt().getSecret() : null;
    if (secret == null || secret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < 32) {
      throw new IllegalStateException("JWT Secret must be defined and at least 256 bits (32 bytes) long.");
    }
  }

  //JWT 
  public String generateToken(User user) {

    Key key = Keys.hmacShaKeyFor(appProperties.getJwt().getSecret().getBytes());
    Map<String, Object> claims = new HashMap<>();

    claims.put(SecurityConstants.ROLE_CLAIM, user.getRole().name());

    var builder = Jwts.builder()
        .setClaims(claims)
        .setSubject(user.getEmail())
        .setIssuedAt(new Date())
        .setExpiration(
            new Date(System.currentTimeMillis() + appProperties.getJwt().getAccessExpiration().toMillis()))
        .signWith(key, SignatureAlgorithm.HS256);

    if (appProperties.getJwt().getIssuer() != null) {
      builder.setIssuer(appProperties.getJwt().getIssuer());
    }

    return builder.compact();
  }

  
  public String extractEmail(String token) {

    Key key = Keys.hmacShaKeyFor(appProperties.getJwt().getSecret().getBytes());

    return Jwts.parserBuilder()
        .setSigningKey(key)
        .build()
        .parseClaimsJws(token)
        .getBody()
        .getSubject();
  }

  public boolean isTokenValid(String token, String email) {

    String extractedEmail = extractEmail(token);

    return extractedEmail.equals(email);
  }
}