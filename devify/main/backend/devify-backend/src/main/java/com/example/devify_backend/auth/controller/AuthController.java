package com.example.devify_backend.auth.controller;

import org.springframework.web.bind.annotation.*;
import com.example.devify_backend.auth.dto.LoginRequest;
import com.example.devify_backend.auth.service.AuthService;

import com.example.devify_backend.auth.dto.LoginResponse;

@RestController
@RequestMapping("/auth")
class AuthController{
  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @PostMapping("/login")
  public LoginResponse login(@RequestBody LoginRequest request) {
    return authService.login(request);
  }

}
