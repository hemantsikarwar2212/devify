package com.example.devify_backend.exception.passwordResetException;

public class PasswordResetTokenRevokedException extends RuntimeException {
    public PasswordResetTokenRevokedException(String message) {
        super(message);
    }
}
