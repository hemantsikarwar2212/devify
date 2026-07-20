package com.example.devify_backend.auth.controller;
// for rest controller
import org.springframework.web.bind.annotation.*;
import com.example.devify_backend.auth.dto.LoginRequest;
import com.example.devify_backend.auth.service.AuthService;
// for login response
import com.example.devify_backend.auth.dto.LoginResponse;

// for refresh token
import com.example.devify_backend.auth.dto.RefreshRequest;
import com.example.devify_backend.auth.dto.RefreshResponse;


// for logout request
import com.example.devify_backend.auth.dto.LogoutRequest;
import com.example.devify_backend.auth.dto.LogoutResponse;

//imports for sessions
import java.util.List;
import org.springframework.security.core.Authentication;
import com.example.devify_backend.session.dto.SessionResponse;

import com.example.devify_backend.auth.dto.LogoutDeviceRequest;
import org.springframework.http.ResponseEntity;


import com.example.devify_backend.verification.service.VerificationService;

import com.example.devify_backend.verification.dto.ResendVerificationRequest;
import com.example.devify_backend.verification.dto.ResendVerificationResponse;


import com.example.devify_backend.passwordreset.dto.ForgotPasswordRequest;
import com.example.devify_backend.passwordreset.dto.ForgotPasswordResponse;
import com.example.devify_backend.passwordreset.service.PasswordResetService;


@RestController
@RequestMapping("/auth")
class AuthController{
  private final AuthService authService;
  private final VerificationService verificationService;
  private final PasswordResetService passwordResetService;


  // constructor for dependency injection
  public AuthController(AuthService authService,VerificationService verificationService,PasswordResetService passwordResetService) {
    this.authService = authService;
    this.verificationService = verificationService;
    this.passwordResetService = passwordResetService;
  }


  // login a user and return a login response
  @PostMapping("/login")
  public LoginResponse login(@RequestBody LoginRequest request) {
    return authService.login(request);
  }



  // refresh a token and return a refresh response
  @PostMapping("/refresh")
  public RefreshResponse refresh( 
      @RequestBody RefreshRequest request) {

    return authService.refresh(request);
  }



  // logout a user and return a logout response

  @PostMapping("/logout")
  public LogoutResponse logout(@RequestBody LogoutRequest request) {
    return authService.logout(request);
  }


  @GetMapping("/sessions")
  public List<SessionResponse> getMySessions(Authentication authentication){
    return authService.getMySessions(authentication.getName());
  }


  @PostMapping("/logout-device")
  public LogoutResponse logoutSession(@RequestBody LogoutDeviceRequest request,
    Authentication authentication){
    return authService.logoutDevice(request.getSessionId(), authentication.getName());
  }


  @PostMapping("/logout-All")
  public LogoutResponse logoutAll(Authentication authentication){
    return authService.logoutAllDevices(authentication.getName());
  }



//////Email verification endpoints ///////////////////////
  @GetMapping("/verify")
public ResponseEntity<String> verifyEmail(
        @RequestParam String token) {

    verificationService.verifyEmailToken(token);

    return ResponseEntity.ok("Email verified successfully");
}


@PostMapping("/resend-verification")
public ResponseEntity<ResendVerificationResponse> resendVerification(
        @RequestBody ResendVerificationRequest request) {

    return ResponseEntity.ok(
            verificationService.resendVerificationEmail(request));
}


@PostMapping("/forget-password")
public ResponseEntity<ForgotPasswordResponse> forgotPassword(
        @RequestBody ForgotPasswordRequest request) {
    return ResponseEntity.ok(
            passwordResetService.forgotPassword(request));
}

}
