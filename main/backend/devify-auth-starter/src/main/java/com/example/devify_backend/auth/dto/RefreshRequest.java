package com.example.devify_backend.auth.dto;

import lombok.Data;

@Data
public class RefreshRequest {

  private String refreshToken;
}