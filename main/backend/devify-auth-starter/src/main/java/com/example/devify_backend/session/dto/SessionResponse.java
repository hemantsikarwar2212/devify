package com.example.devify_backend.session.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class SessionResponse {

  private Long id;

  private String createdAt;

  private String expiresAt;

  private boolean revoked;

  private String ipAddress;

  private String userAgent;

  private String deviceType;
}