package com.example.devify_backend.exception.sessionException;

public class SessionExpiredException extends RuntimeException {
  public SessionExpiredException(String message) {
    super(message);
  }
}
