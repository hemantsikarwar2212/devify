package com.example.devify_backend.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class LoginRequest {

  @NotBlank(message = "Email cannot be blank")
  @Email(message = "Email must be a valid email address")
  public String email;

  @NotBlank(message = "Password cannot be blank")
  public String password;
}