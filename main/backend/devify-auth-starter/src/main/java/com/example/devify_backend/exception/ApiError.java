package com.example.devify_backend.exception;

public record ApiError(
    String message,
    int status,
    String timestamp
) {}