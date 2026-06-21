package com.example.devify_backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
  
  // handle invalid credentials exception
  @ExceptionHandler(InvalidCredentialsException.class)
  public ResponseEntity<String> handleInvalidCredentials(
      InvalidCredentialsException ex) {

    return new ResponseEntity<>(
        ex.getMessage(),
        HttpStatus.UNAUTHORIZED);
  }


// handle session expired exception
  @ExceptionHandler(SessionExpiredException.class)
  public ResponseEntity<String> handleSessionExpired(
      SessionExpiredException ex) {

    return new ResponseEntity<>(
        ex.getMessage(),
        HttpStatus.UNAUTHORIZED);
  }


  // handle session revoked exception
  @ExceptionHandler(SessionRevokedException.class)
  public ResponseEntity<String> handleSessionRevoked(
      SessionRevokedException ex) {

    return new ResponseEntity<>(
        ex.getMessage(),
        HttpStatus.UNAUTHORIZED);
  }


  // handle session not found exception
  @ExceptionHandler(SessionNotFoundException.class)
  public ResponseEntity<String> handleSessionNotFound(
      SessionNotFoundException ex) {

    return new ResponseEntity<>(
        ex.getMessage(),
        HttpStatus.UNAUTHORIZED);
  }


}