package com.example.devify_backend.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map; 

import com.example.devify_backend.user.entity.User;

@Service
public class JwtService {

  @Value("${jwt.secret}")
  private String secretKey;
  

  //JWT 
  public String generateToken(User user) {

    Key key = Keys.hmacShaKeyFor(secretKey.getBytes());
    Map<String, Object> claims = new HashMap<>();

claims.put("role", user.getRole().name());

    return Jwts.builder()
    .setClaims(claims)
        .setSubject(user.getEmail())
        .setIssuedAt(new Date())
        .setExpiration(
            new Date(System.currentTimeMillis() + 1000*60*60))
        .signWith(key, SignatureAlgorithm.HS256)
        .compact();
  }
  
  public String extractEmail(String token) {

    Key key = Keys.hmacShaKeyFor(secretKey.getBytes());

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