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


// import com.example.devify_backend.passwordreset.dto.ForgotPasswordRequest;
// import com.example.devify_backend.passwordreset.dto.ForgotPasswordResponse;
// import com.example.devify_backend.passwordreset.service.PasswordResetService;


import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AuthController{
  private final AuthService authService;
  private final VerificationService verificationService;
  // private final PasswordResetService passwordResetService;


  // constructor for dependency injection
  public AuthController(AuthService authService,VerificationService verificationService) {
    this.authService = authService;
    this.verificationService = verificationService;
    // this.passwordResetService = passwordResetService;
  }


  // login a user and return a login response
  @PostMapping("/login")
  public LoginResponse login(@Valid @RequestBody LoginRequest request) {
    return authService.login(request);
  }



  // refresh a token and return a refresh response
  @PostMapping("/refresh")
  public RefreshResponse refresh( 
      @Valid @RequestBody RefreshRequest request) {

    return authService.refresh(request);
  }



  // logout a user and return a logout response

  @PostMapping("/logout")
  public LogoutResponse logout(@Valid @RequestBody LogoutRequest request) {
    return authService.logout(request);
  }


  @GetMapping("/sessions")
  public List<SessionResponse> getMySessions(Authentication authentication){
    return authService.getMySessions(authentication.getName());
  }


  @PostMapping("/logout-device")
  public LogoutResponse logoutSession(@Valid @RequestBody LogoutDeviceRequest request,
    Authentication authentication){
    return authService.logoutDevice(request.getSessionId(), authentication.getName());
  }


  @PostMapping("/logout-all")
  public LogoutResponse logoutAll(Authentication authentication){
    return authService.logoutAllDevices(authentication.getName());
  }



//////Email verification endpoints ///////////////////////
  @GetMapping(value = "/verify", params = "token")
  public ResponseEntity<String> verifyEmail(
        @RequestParam String token) {

    verificationService.verifyEmailToken(token);

    return ResponseEntity.ok("Email verified successfully");
}


@PostMapping("/resend-verification")
public ResponseEntity<ResendVerificationResponse> resendVerification(
        @jakarta.validation.Valid @RequestBody ResendVerificationRequest request) {

    return ResponseEntity.ok(
            verificationService.resendVerificationEmail(request));
}


}
