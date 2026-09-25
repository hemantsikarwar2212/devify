package com.example.devify_backend.session.service;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.session.entity.Session;
import com.example.devify_backend.session.repository.SessionRepository;
import com.example.devify_backend.user.entity.User;
import org.springframework.stereotype.Service;

import java.util.*;

import java.time.LocalDateTime;
import java.util.UUID;

import com.example.devify_backend.session.dto.SessionResponse;
import org.springframework.transaction.annotation.Transactional;


// imports for sessionException handling -------
import com.example.devify_backend.exception.sessionException.SessionExpiredException;
import com.example.devify_backend.exception.sessionException.SessionNotFoundException;
import com.example.devify_backend.exception.sessionException.SessionRevokedException;

@Service
public class SessionService {

  private final SessionRepository sessionRepository;
  private final AppProperties appProperties;

  public SessionService(SessionRepository sessionRepository, AppProperties appProperties) {
    this.sessionRepository = sessionRepository;
    this.appProperties = appProperties;
  }
// create a new session for a user
  public Session createSession(User user, String ipAddress, String userAgent) {

    Session session = new Session();

    String refreshToken = UUID.randomUUID().toString();

    LocalDateTime now = LocalDateTime.now();

    session.setUser(user);
    session.setRefreshToken(refreshToken);
    session.setCreatedAt(now);
    session.setExpiresAt(now.plus(appProperties.getJwt().getRefreshExpiration()));
    session.setRevoked(false);
    session.setIpAddress(ipAddress);
    session.setUserAgent(userAgent);
    session.setDeviceType(parseDeviceType(userAgent));

    return sessionRepository.save(session);
  }

  // Backward-compatible overload for internal callers (e.g., OAuth2)
  public Session createSession(User user) {
    return createSession(user, null, null);
  }




// validate a session, check if the session is revoked or expired.
  public Session validateSession(String refreshToken) {

    Session session = sessionRepository
        .findByRefreshToken(refreshToken)
        .orElseThrow(() -> new SessionNotFoundException(
            "Session not found"));

    if (session.isRevoked()) {
      throw new SessionRevokedException(
          "Session revoked");
    }

    if (session.getExpiresAt().isBefore(LocalDateTime.now())) {
      throw new SessionExpiredException(
          "Session expired");
    }

    return session;
  }

// revoke a session
@Transactional
public void revokeSession(String refreshToken) {

  Session session = validateSession(refreshToken);

  session.setRevoked(true);

  sessionRepository.save(session);
}


// get all sessions for a user
public List<SessionResponse> getUserSessions(
    User user) {

  List<Session> sessions = sessionRepository.findAllByUser(user);

  List<SessionResponse> responses = new ArrayList<>();

  for (Session session : sessions) {

    responses.add(
        toSessionResponse(session));
  }

  return responses;
}




// revoke all sessions for a user
@Transactional
public void revokeAllSessions(User user) {
    List<Session> sessions = sessionRepository.findAllByUser(user);
    if (sessions != null) {
        for (Session session : sessions) {
            session.setRevoked(true);
        }
    }
    sessionRepository.revokeAllByUser(user);
}

// convert session to session response
private SessionResponse toSessionResponse(
    Session session) {

  return new SessionResponse(
      session.getId(),
      session.getCreatedAt().toString(),
      session.getExpiresAt().toString(),
      session.isRevoked(),
      session.getIpAddress(),
      session.getUserAgent(),
      session.getDeviceType());
}




public Session findSessionById(
    Long sessionId) {

  return sessionRepository
      .findById(sessionId)
      .orElseThrow(() -> new SessionNotFoundException(
          "Session not found"));
}



// Method to revoke a session using ID ---; 
@Transactional
public void revokeSessionById(
    Long sessionId) {

  Session session = findSessionById(
      sessionId);

  session.setRevoked(true);

  sessionRepository.save(session);
}

// Simple User-Agent to device type parser
private String parseDeviceType(String userAgent) {
    if (userAgent == null || userAgent.isBlank()) {
        return "Unknown";
    }
    String ua = userAgent.toLowerCase();
    if (ua.contains("mobile") || ua.contains("android") || ua.contains("iphone")) {
        return "Mobile";
    } else if (ua.contains("tablet") || ua.contains("ipad")) {
        return "Tablet";
    } else {
        return "Desktop";
    }
}
}