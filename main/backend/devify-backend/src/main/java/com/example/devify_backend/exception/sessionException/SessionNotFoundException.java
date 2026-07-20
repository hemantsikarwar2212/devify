package com.example.devify_backend.exception.sessionException;

public class SessionNotFoundException extends RuntimeException {
  public SessionNotFoundException(String message){
    super(message);
  }
}
