package com.example.devify_backend.auth.dto;

public record RefreshResponse(
    String accessToken,
    String refreshToken
) {
    public String getAccessToken() { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
}