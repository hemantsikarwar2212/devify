package com.example.devify_backend.exception;


public class SessionNotFoundException extends RuntimeException {
  public SessionNotFoundException(String message){
    super(message);
  }
}