package com.example.devify_backend.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RefreshResponse {

  private String accessToken;

  private String refreshToken;
}