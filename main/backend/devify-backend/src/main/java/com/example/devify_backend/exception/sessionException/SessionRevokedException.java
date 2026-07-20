package com.example.devify_backend.exception.sessionException;

public class SessionRevokedException extends RuntimeException {
  public SessionRevokedException(String message) {
    super(message);
  }
}
