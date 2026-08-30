package com.example.devify_backend.exception.passwordResetException;

public class SamePasswordException extends RuntimeException {

    public SamePasswordException(String message) {
        super(message);
    }
}