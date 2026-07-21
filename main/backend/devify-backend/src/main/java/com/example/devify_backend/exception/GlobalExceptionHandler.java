package com.example.devify_backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import com.example.devify_backend.exception.verificationException.EmailNotVerifiedException;
import com.example.devify_backend.exception.authException.InvalidCredentialsException;
import com.example.devify_backend.exception.sessionException.SessionAccessDeniedException;
import com.example.devify_backend.exception.sessionException.SessionExpiredException;
import com.example.devify_backend.exception.sessionException.SessionNotFoundException;
import com.example.devify_backend.exception.sessionException.SessionRevokedException;
import com.example.devify_backend.exception.userException.UserAlreadyExistsException;
import com.example.devify_backend.exception.userException.UserNotFoundException;
import com.example.devify_backend.exception.passwordResetException.InvalidPasswordResetTokenException;
import com.example.devify_backend.exception.passwordResetException.PasswordResetTokenExpiredException;
import com.example.devify_backend.exception.passwordResetException.PasswordResetTokenRevokedException;
import com.example.devify_backend.exception.passwordResetException.PasswordResetTokenUsedException;
import com.example.devify_backend.exception.passwordResetException.SamePasswordException;




@RestControllerAdvice
public class GlobalExceptionHandler {
  
  // Handlers for 401 Unauthorized exceptions
  @ExceptionHandler({
      InvalidCredentialsException.class,
      SessionExpiredException.class,
      SessionRevokedException.class,
      SessionNotFoundException.class
  })
  public ResponseEntity<ApiError> handleUnauthorized(RuntimeException ex) {
    return buildErrorResponse(ex.getMessage(), HttpStatus.UNAUTHORIZED);
  }

  // Handlers for 400 Bad Request exceptions
  @ExceptionHandler({
      InvalidPasswordResetTokenException.class,
      PasswordResetTokenExpiredException.class,
      PasswordResetTokenRevokedException.class,
      PasswordResetTokenUsedException.class,
      SamePasswordException.class
  })
  public ResponseEntity<ApiError> handleBadRequest(RuntimeException ex) {
    return buildErrorResponse(ex.getMessage(), HttpStatus.BAD_REQUEST);
  }

  // Handler for DTO validation errors (@Valid failures)
  @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
  public ResponseEntity<ApiError> handleValidationException(org.springframework.web.bind.MethodArgumentNotValidException ex) {
    String errorMessage = ex.getBindingResult().getFieldErrors().stream()
        .map(error -> error.getField() + ": " + error.getDefaultMessage())
        .collect(java.util.stream.Collectors.joining(", "));
    return buildErrorResponse(errorMessage.isEmpty() ? "Validation failed" : errorMessage, HttpStatus.BAD_REQUEST);
  }

  // Handle user already exists exception (409 Conflict)
  @ExceptionHandler(UserAlreadyExistsException.class)
  public ResponseEntity<ApiError> handleUserAlreadyExists(UserAlreadyExistsException ex) {
    return buildErrorResponse(ex.getMessage(), HttpStatus.CONFLICT);
  }

  // Handle session access denied / email not verified / security access denied (403 Forbidden)
  @ExceptionHandler({
      SessionAccessDeniedException.class,
      EmailNotVerifiedException.class,
      org.springframework.security.access.AccessDeniedException.class,
      org.springframework.security.authorization.AuthorizationDeniedException.class
  })
  public ResponseEntity<ApiError> handleForbidden(Exception ex) {
    return buildErrorResponse(ex.getMessage() != null ? ex.getMessage() : "Access denied", HttpStatus.FORBIDDEN);
  }

  // User Not Found (404 Not Found)
  @ExceptionHandler(UserNotFoundException.class)
  public ResponseEntity<ApiError> handleUserNotFound(UserNotFoundException ex) {
    return buildErrorResponse(ex.getMessage(), HttpStatus.NOT_FOUND);
  }

  // Generic exception fallback (500 Internal Server Error)
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiError> handleGenericException(Exception ex) {
    return buildErrorResponse("Something went wrong", HttpStatus.INTERNAL_SERVER_ERROR);
  }

  // Helper method to build standard ApiError response
  private ResponseEntity<ApiError> buildErrorResponse(String message, HttpStatus status) {
    ApiError error = new ApiError(
        message,
        status.value(),
        LocalDateTime.now().toString());

    return new ResponseEntity<>(error, status);
  }
}