package com.example.devify_backend.session.dto;

public record SessionResponse(
    Long id,
    String createdAt,
    String expiresAt,
    boolean revoked,
    String ipAddress,
    String userAgent,
    String deviceType
) {
  public SessionResponse(Long id, String createdAt, String expiresAt, boolean revoked) {
    this(id, createdAt, expiresAt, revoked, null, null, null);
  }

  public Long getId() { return id; }
  public String getCreatedAt() { return createdAt; }
  public String getExpiresAt() { return expiresAt; }
  public boolean isRevoked() { return revoked; }
  public String getIpAddress() { return ipAddress; }
  public String getUserAgent() { return userAgent; }
  public String getDeviceType() { return deviceType; }
}