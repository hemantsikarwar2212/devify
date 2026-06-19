package com.example.devify_backend.auth.service;

import com.example.devify_backend.auth.dto.LoginRequest;
import com.example.devify_backend.exception.InvalidCredentialsException;
import com.example.devify_backend.security.JwtService;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


//for session management
import com.example.devify_backend.session.service.SessionService;
import com.example.devify_backend.session.entity.Session;
import com.example.devify_backend.auth.dto.LoginResponse;

@Service
public class AuthService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final SessionService sessionService;

public AuthService(UserRepository userRepository,
    PasswordEncoder passwordEncoder,
    JwtService jwtService,
    SessionService sessionService){
      this.userRepository = userRepository;
      this.passwordEncoder = passwordEncoder;
      this.jwtService = jwtService;
      this.sessionService = sessionService;
    }

  public String login(LoginRequest request) {

    User user = userRepository.findByEmail(request.email)
        .orElseThrow(() ->  new InvalidCredentialsException("User not found"));

    boolean passwordMatches = passwordEncoder.matches(request.password, user.getPassword());

    if (!passwordMatches) {
      throw new InvalidCredentialsException("Invalid password");
    }
    return jwtService.generateToken(user.getEmail());
  }
}