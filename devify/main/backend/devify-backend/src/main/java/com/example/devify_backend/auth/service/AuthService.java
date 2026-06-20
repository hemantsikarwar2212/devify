package com.example.devify_backend.auth.service;


import com.example.devify_backend.auth.dto.LoginRequest;
import com.example.devify_backend.exception.InvalidCredentialsException;
import com.example.devify_backend.security.JwtService;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

// for refresh token
import com.example.devify_backend.auth.dto.RefreshRequest;
import com.example.devify_backend.auth.dto.RefreshResponse;

// for logout request
import com.example.devify_backend.auth.dto.LogoutRequest;
import com.example.devify_backend.auth.dto.LogoutResponse;


// for login response
import com.example.devify_backend.auth.dto.LoginResponse;
import com.example.devify_backend.session.entity.Session;

//for session management
import com.example.devify_backend.session.service.SessionService;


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
    SessionService sessionService){
      this.userRepository = userRepository;
      this.passwordEncoder = passwordEncoder;
      this.jwtService = jwtService;
      this.sessionService = sessionService;
    }


    // login a user and return a login response
  public LoginResponse login(LoginRequest request) {

    User user = userRepository.findByEmail(request.email)
        .orElseThrow(() ->  new InvalidCredentialsException("User not found"));

    boolean passwordMatches = passwordEncoder.matches(request.password, user.getPassword());
    if (!passwordMatches) {
      throw new InvalidCredentialsException("Invalid password");
    }

    String accessToken = jwtService.generateToken(user.getEmail());

    Session session = sessionService.createSession(user);

    String refreshToken = session.getRefreshToken();

    return new LoginResponse(accessToken, refreshToken);
  }

  // refresh a token and return a refresh response
  public RefreshResponse refresh(RefreshRequest request) {

    Session session = sessionService.validateSession(
        request.getRefreshToken());

    String accessToken = jwtService.generateToken(
        session.getUser().getEmail());

    return new RefreshResponse(accessToken);
  }

// logout a user and return a logout response
public LogoutResponse logout(LogoutRequest request) {
  sessionService.revokeSession(request.getRefreshToken());
  return new LogoutResponse("Logged out successfully");
}

}