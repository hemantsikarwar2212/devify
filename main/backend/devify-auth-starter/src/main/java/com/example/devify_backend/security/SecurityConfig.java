package com.example.devify_backend.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.security.JwtAuthenticationEntryPoint;

import java.util.ArrayList;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
  private final JwtAuthenticationFilter jwtAuthenticationFilter;
  private final JwtAuthenticationEntryPoint authenticationEntryPoint;
  private final com.example.devify_backend.security.oauth2.handler.OAuth2AuthenticationSuccessHandler oauth2SuccessHandler;
  private final com.example.devify_backend.security.oauth2.handler.OAuth2AuthenticationFailureHandler oauth2FailureHandler;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private AppProperties appProperties;

  public SecurityConfig(
      JwtAuthenticationFilter jwtAuthenticationFilter,
      JwtAuthenticationEntryPoint authenticationEntryPoint,
      com.example.devify_backend.security.oauth2.handler.OAuth2AuthenticationSuccessHandler oauth2SuccessHandler,
      com.example.devify_backend.security.oauth2.handler.OAuth2AuthenticationFailureHandler oauth2FailureHandler) {
    this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    this.authenticationEntryPoint = authenticationEntryPoint;
    this.oauth2SuccessHandler = oauth2SuccessHandler;
    this.oauth2FailureHandler = oauth2FailureHandler;
  }

  // ponytail: bcrypt strength 10, argon2id if high-security compliance requires it
  @Bean
  @ConditionalOnMissingBean(org.springframework.security.crypto.password.PasswordEncoder.class)
  public org.springframework.security.crypto.password.PasswordEncoder passwordEncoder() {
    return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
  }

  @Bean
  @ConditionalOnMissingBean(SecurityFilterChain.class)
  public SecurityFilterChain securityFilterChain(HttpSecurity http)
      throws Exception {

    List<String> permitAllPaths = new ArrayList<>(List.of(
        "/health",
        "/api/auth/**",
        "/auth/login",
        "/auth/register",
        "/auth/verify",
        "/auth/forgot-password",
        "/auth/reset-password",
        "/auth/success",
        "/auth/resend-verification",
        "/auth/refresh",
        "/auth/logout",
        "/auth/*.html",
        "/auth/*.css",
        "/auth/*.js",
        "/auth/auth.css",
        "/auth/auth.js",
        "/*.html",
        "/*.css",
        "/*.js",
        "/favicon.ico"
    ));

    if (appProperties != null && appProperties.getSecurity() != null && appProperties.getSecurity().getPublicPaths() != null) {
        permitAllPaths.addAll(appProperties.getSecurity().getPublicPaths());
    }

    http
        .csrf(csrf -> csrf.disable())
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(exception -> exception.authenticationEntryPoint(authenticationEntryPoint))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(
                org.springframework.http.HttpMethod.POST, "/users")
            .permitAll()
            .requestMatchers(permitAllPaths.toArray(new String[0]))
            .permitAll()
            .anyRequest().authenticated());

    if (appProperties == null || appProperties.getOauth2() == null || appProperties.getOauth2().isEnabled()) {
        http.oauth2Login(oauth2 -> oauth2
            .successHandler(oauth2SuccessHandler)
            .failureHandler(oauth2FailureHandler));
    }

    http.addFilterBefore(
            jwtAuthenticationFilter,
            UsernamePasswordAuthenticationFilter.class);

    return http.build();
  }
}