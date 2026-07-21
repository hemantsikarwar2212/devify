package com.example.devify_backend.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CreateUserRequest {

  @NotBlank(message = "Name cannot be blank")
  @Size(min = 2, max = 50, message = "Name must be between 2 and 50 characters")
  public String name;

  @NotBlank(message = "Email cannot be blank")
  @Email(message = "Email must be a valid email address")
  public String email;

  @NotBlank(message = "Password cannot be blank")
  @Pattern(
      regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).{8,}$",
      message = "Password must contain at least one uppercase letter, one lowercase letter, one digit, and one special character, and be at least 8 characters long")
  public String password;
}