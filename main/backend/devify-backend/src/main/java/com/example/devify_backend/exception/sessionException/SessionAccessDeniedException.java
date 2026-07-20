package com.example.devify_backend.exception.sessionException;

public class SessionAccessDeniedException extends RuntimeException {
  public SessionAccessDeniedException(String message){
    super(message);
  }
}
