package com.example.devify_backend.auth.service;

import com.example.devify_backend.auth.dto.LoginRequest;
import com.example.devify_backend.exception.authException.InvalidCredentialsException;
import com.example.devify_backend.exception.sessionException.SessionAccessDeniedException;
import com.example.devify_backend.security.JwtService;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

// for refresh token
import com.example.devify_backend.auth.dto.RefreshRequest;
import com.example.devify_backend.auth.dto.RefreshResponse;

// for logout request
import com.example.devify_backend.auth.dto.LogoutRequest;
import com.example.devify_backend.auth.dto.LogoutResponse;
// import com.example.devify_backend.auth.dto.LogoutDeviceRequest;

// for login response
import com.example.devify_backend.auth.dto.LoginResponse;
import com.example.devify_backend.session.entity.Session;

//for session management
import com.example.devify_backend.session.service.SessionService;

import java.util.List;
import com.example.devify_backend.session.dto.SessionResponse;


import com.example.devify_backend.exception.verificationException.EmailNotVerifiedException;
@Service
public class AuthService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final SessionService sessionService;

  // constructor for dependency injection
  public AuthService(UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      JwtService jwtService,
      SessionService sessionService) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.sessionService = sessionService;
  }

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private com.example.devify_backend.logging.AuthLogger authLogger = new com.example.devify_backend.logging.AuthLogger();

  // login a user and return a login response
  public LoginResponse login(LoginRequest request) {
    return login(request, null);
  }

  public LoginResponse login(LoginRequest request, HttpServletRequest httpRequest) {

    User user = userRepository.findByEmail(request.email)
        .orElseThrow(() -> {
            authLogger.loginFailure(request.email, "User not found", null);
            return new InvalidCredentialsException("Invalid email or password");
        });

    boolean passwordMatches = passwordEncoder.matches(request.password, user.getPassword());
    if (!passwordMatches) {
      authLogger.loginFailure(request.email, "Bad credentials", null);
      throw new InvalidCredentialsException("Invalid email or password");
    }

    // check if email is verified
    if (!user.isEnabled()) {
      authLogger.loginFailure(request.email, "Email not verified", null);
      throw new EmailNotVerifiedException(
              "Please verify your email before logging in.");
    }

    String accessToken = jwtService.generateToken(user);
    Session session;
    if (httpRequest != null) {
      String ipAddress = extractClientIp(httpRequest);
      String userAgent = httpRequest.getHeader("User-Agent");
      session = sessionService.createSession(user, ipAddress, userAgent);
    } else {
      session = sessionService.createSession(user);
    }
    String refreshToken = session.getRefreshToken();

    authLogger.loginSuccess(user.getEmail(), "LOCAL", null);

    return new LoginResponse(accessToken, refreshToken);
  }

  // refresh a token and return a refresh response
  @Transactional
  public RefreshResponse refresh(RefreshRequest request) {

    Session session = sessionService.validateSession(
        request.getRefreshToken());

    String accessToken = jwtService.generateToken(session.getUser());

    Session newSession = sessionService.createSession(
        session.getUser(),
        session.getIpAddress(),
        session.getUserAgent()
    );

    sessionService.revokeSession(request.getRefreshToken());
    authLogger.tokenRefreshed(session.getUser().getEmail(), session.getIpAddress());

    return new RefreshResponse(accessToken, newSession.getRefreshToken());
  }

  // logout a user and return a logout response
  public LogoutResponse logout(LogoutRequest request) {
    sessionService.revokeSession(request.getRefreshToken());
    authLogger.logout(null, null);
    return new LogoutResponse("Logged out successfully");
  }

  // get all sessions for current user
  public List<SessionResponse> getMySessions(
      String email) {

    User user = userRepository
        .findByEmail(email)
        .orElseThrow(() -> new InvalidCredentialsException(
            "User not found"));

    return sessionService.getUserSessions(user);
  }

  // logout Device logic using session ID;
  public LogoutResponse logoutDevice(
      Long sessionId,
      String email) {

    User currentUser = userRepository
        .findByEmail(email)
        .orElseThrow(() -> new InvalidCredentialsException(
            "User not found"));

    Session session = sessionService.findSessionById(
        sessionId);

    if (!session.getUser().getId()
        .equals(currentUser.getId())) {

      throw new SessionAccessDeniedException(
          "You cannot access this session");
    }

    if (session.isRevoked()) {
      return new LogoutResponse(
          "Session already logged out");
    }

    sessionService.revokeSessionById(
        sessionId);

    return new LogoutResponse(
        "Session logged out successfully");
  }

  // logout all device functionality ::::::
  public LogoutResponse logoutAllDevices(
      String email) {

    User user = userRepository
        .findByEmail(email)
        .orElseThrow(() -> new InvalidCredentialsException(
            "User not found"));

    sessionService.revokeAllSessions(user);

    return new LogoutResponse(
        "Logged out from all devices");
  }

  public com.example.devify_backend.user.dto.UserResponse getCurrentUser(String email) {
    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new InvalidCredentialsException("User not found"));

    return new com.example.devify_backend.user.dto.UserResponse(
        user.getId(),
        user.getName(),
        user.getEmail(),
        user.getRole(),
        user.isEnabled(),
        user.isEmailVerified()
    );
  }

  @Transactional
  public com.example.devify_backend.auth.dto.ChangePasswordResponse changePassword(
      String email,
      com.example.devify_backend.auth.dto.ChangePasswordRequest request) {

    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new InvalidCredentialsException("User not found"));

    if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
      throw new InvalidCredentialsException("Current password does not match");
    }

    if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
      throw new com.example.devify_backend.exception.passwordResetException.SamePasswordException(
          "New password must be different from current password");
    }

    user.setPassword(passwordEncoder.encode(request.newPassword()));
    userRepository.save(user);

    sessionService.revokeAllSessions(user);

    return new com.example.devify_backend.auth.dto.ChangePasswordResponse("Password changed successfully. Please log in again.", true);
  }

  // Extract client IP, supporting X-Forwarded-For for reverse proxies
  private String extractClientIp(HttpServletRequest request) {
    String xForwardedFor = request.getHeader("X-Forwarded-For");
    if (xForwardedFor != null && !xForwardedFor.isBlank()) {
      return xForwardedFor.split(",")[0].trim();
    }
    return request.getRemoteAddr();
  }

}
