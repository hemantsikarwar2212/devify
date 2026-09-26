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

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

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
  @ConditionalOnMissingBean(CorsConfigurationSource.class)
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();

    List<String> origins = new ArrayList<>();
    if (appProperties != null && appProperties.getCors() != null && appProperties.getCors().getAllowedOrigins() != null) {
      origins.addAll(appProperties.getCors().getAllowedOrigins());
    }
    if (appProperties != null && appProperties.getFrontendUrl() != null && !origins.contains(appProperties.getFrontendUrl())) {
      origins.add(appProperties.getFrontendUrl());
    }
    if (origins.isEmpty()) {
      origins.add("http://localhost:5173");
      origins.add("http://localhost:3000");
    }

    configuration.setAllowedOriginPatterns(origins);
    configuration.setAllowedMethods(appProperties != null && appProperties.getCors() != null && appProperties.getCors().getAllowedMethods() != null 
        ? appProperties.getCors().getAllowedMethods() 
        : List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    configuration.setAllowedHeaders(List.of("*"));
    configuration.setExposedHeaders(List.of(
        "X-RateLimit-Limit",
        "X-RateLimit-Remaining",
        "Retry-After",
        "X-Request-ID",
        "traceparent"
    ));
    configuration.setAllowCredentials(true);
    configuration.setMaxAge(3600L);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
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
        .cors(cors -> cors.configurationSource(corsConfigurationSource()))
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