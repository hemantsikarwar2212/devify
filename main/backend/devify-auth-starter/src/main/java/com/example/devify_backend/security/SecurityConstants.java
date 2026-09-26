package com.example.devify_backend.security;

public final class SecurityConstants {

    private SecurityConstants() {}

    public static final String AUTHORIZATION_HEADER = org.springframework.http.HttpHeaders.AUTHORIZATION;
    public static final String BEARER_PREFIX = "Bearer ";
    public static final String ROLE_CLAIM = "role";
    public static final String ROLE_PREFIX = "ROLE_";
    public static final String VERIFY_EMAIL_ENDPOINT = "/auth/verify?token=";
    public static final String RESET_PASSWORD_ENDPOINT = "/auth/reset-password?token=";
}
