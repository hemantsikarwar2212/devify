package com.example.devify_backend.auth.dto;

public record LogoutResponse(String message) {
  public String getMessage() { return message; }
}