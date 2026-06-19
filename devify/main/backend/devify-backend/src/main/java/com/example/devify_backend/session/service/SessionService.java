package com.example.devify_backend.session.service;

import com.example.devify_backend.session.entity.Session;
import com.example.devify_backend.session.repository.SessionRepository;
import com.example.devify_backend.user.entity.User;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class SessionService {

  private final SessionRepository sessionRepository;

  public SessionService(SessionRepository sessionRepository) {
    this.sessionRepository = sessionRepository;
  }

  public Session createSession(User user) {

    Session session = new Session();

    String refreshToken = UUID.randomUUID().toString();

    LocalDateTime now = LocalDateTime.now();

    session.setUser(user);
    session.setRefreshToken(refreshToken);
    session.setCreatedAt(now);
    session.setExpiresAt(now.plusDays(15));
    session.setRevoked(false);

    return sessionRepository.save(session);
  }
}