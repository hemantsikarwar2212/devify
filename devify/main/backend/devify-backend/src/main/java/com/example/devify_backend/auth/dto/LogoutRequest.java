package com.example.devify_backend.auth.dto;

import lombok.Data;

@Data
public class LogoutRequest {

  private String refreshToken;
}