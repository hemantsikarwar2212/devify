package com.example.devify_backend.exception.verificationException;


public class EmailNotVerifiedException extends RuntimeException {
    public EmailNotVerifiedException   (String message){
        super(message);
    }
}