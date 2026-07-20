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

// handle session access denied exception
  @ExceptionHandler(SessionAccessDeniedException.class)
  public ResponseEntity<ApiError> SessionAccessDeniedException(SessionAccessDeniedException ex){
    return buildErrorResponse(ex.getMessage(),HttpStatus.FORBIDDEN);
  }

// handle invalid password reset token exception
  @ExceptionHandler(InvalidPasswordResetTokenException.class)
  public ResponseEntity<ApiError> handleInvalidPasswordResetToken(
      InvalidPasswordResetTokenException ex) {
    return buildErrorResponse(ex.getMessage(), HttpStatus.BAD_REQUEST);
  }


  //Handle Password Reset Token Expired Exception
  @ExceptionHandler(PasswordResetTokenExpiredException.class)
  public ResponseEntity<ApiError> handlePasswordResetTokenExpired(
      PasswordResetTokenExpiredException ex) {
    return buildErrorResponse(ex.getMessage(), HttpStatus.BAD_REQUEST);
  }


//Handle Password Reset Token Revoked Exception
  @ExceptionHandler(PasswordResetTokenRevokedException.class)
  public ResponseEntity<ApiError> handlePasswordResetTokenRevoked(
      PasswordResetTokenRevokedException ex) {
    return buildErrorResponse(ex.getMessage(), HttpStatus.BAD_REQUEST);
  }


//Handle Password Reset Token Used Exception
  @ExceptionHandler(PasswordResetTokenUsedException.class)
  public ResponseEntity<ApiError> handlePasswordResetTokenUsed(
      PasswordResetTokenUsedException ex) {
    return buildErrorResponse(ex.getMessage(), HttpStatus.BAD_REQUEST);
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

//Handle Email Not Verified Exception
  @ExceptionHandler(EmailNotVerifiedException.class)
  public ResponseEntity<ApiError> EmailNotVerifiedException (EmailNotVerifiedException ex){
    return buildErrorResponse(ex.getMessage(),HttpStatus.FORBIDDEN);
  }


  //Handle Same Password Exception
  @ExceptionHandler(SamePasswordException.class)
  public ResponseEntity<ApiError> SamePasswordException (SamePasswordException ex){
    return buildErrorResponse(ex.getMessage(),HttpStatus.BAD_REQUEST);
  }
}