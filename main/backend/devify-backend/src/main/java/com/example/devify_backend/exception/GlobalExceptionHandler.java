package com.example.devify_backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import com.example.devify_backend.exception.verificationException.EmailNotVerifiedException;

@RestControllerAdvice
public class GlobalExceptionHandler {
  
  // API Error for Invalid Credentials Exception
  @ExceptionHandler(InvalidCredentialsException.class)
  public ResponseEntity<ApiError> handleInvalidCredentials(
      InvalidCredentialsException ex) {

   return buildErrorResponse(ex.getMessage(), HttpStatus.UNAUTHORIZED);
  }


// handle session expired exception
  @ExceptionHandler(SessionExpiredException.class)
  public ResponseEntity<ApiError> handleSessionExpired(
      SessionExpiredException ex) {

    return buildErrorResponse(
        ex.getMessage(),
        HttpStatus.UNAUTHORIZED);
  }


  // handle session revoked exception
  @ExceptionHandler(SessionRevokedException.class)
  public ResponseEntity<ApiError> handleSessionRevoked(
      SessionRevokedException ex) {

    return buildErrorResponse(
        ex.getMessage(),
        HttpStatus.UNAUTHORIZED);
  }


  // handle session not found exception
  @ExceptionHandler(SessionNotFoundException.class)
  public ResponseEntity<ApiError> handleSessionNotFound(
      SessionNotFoundException ex) {

    return buildErrorResponse(
        ex.getMessage(),
        HttpStatus.UNAUTHORIZED);
  }



// handle generic exception :: for unexpected errors like database errors, etc.
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiError> handleGenericException(
      Exception ex) {

    return buildErrorResponse(
        "Something went wrong",
        HttpStatus.INTERNAL_SERVER_ERROR);
  }


  // handle user already exists exception
@ExceptionHandler(UserAlreadyExistsException.class)
public ResponseEntity<ApiError> handleUserAlreadyExists(
    UserAlreadyExistsException ex) {

    return buildErrorResponse(
        ex.getMessage(),
        HttpStatus.CONFLICT);
  }


  @ExceptionHandler(SessionAccessDeniedException.class)
  public ResponseEntity<ApiError> SessionAccessDeniedException(SessionAccessDeniedException ex){
    return buildErrorResponse(ex.getMessage(),HttpStatus.FORBIDDEN);
  }


// build error response for all exceptions
  private ResponseEntity<ApiError> buildErrorResponse(
      String message,
      HttpStatus status) {

    ApiError error = new ApiError(
        message,
        status.value(),
        LocalDateTime.now().toString());

    return new ResponseEntity<>(
        error,
        status);
  }


  //User Not Found
  @ExceptionHandler(UserNotFoundException.class)
  public ResponseEntity<ApiError> UserNotFoundException(
      UserNotFoundException ex) {

    return buildErrorResponse(
        ex.getMessage(),
        HttpStatus.NOT_FOUND);
  }


  @ExceptionHandler(EmailNotVerifiedException.class)
  public ResponseEntity<ApiError> EmailNotVerifiedException (EmailNotVerifiedException ex){
    return buildErrorResponse(ex.getMessage(),HttpStatus.FORBIDDEN);
  }
}