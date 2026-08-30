package com.example.devify_backend.passwordreset.controller;

import org.springframework.web.bind.annotation.*;


import com.example.devify_backend.passwordreset.service.PasswordResetService;



import org.springframework.http.ResponseEntity;

import com.example.devify_backend.passwordreset.dto.ForgotPasswordRequest;
import com.example.devify_backend.passwordreset.dto.ForgotPasswordResponse;

import com.example.devify_backend.passwordreset.dto.ResetPasswordRequest;
import com.example.devify_backend.passwordreset.dto.ResetPasswordResponse;
import com.example.devify_backend.exception.passwordResetException.SamePasswordException;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    public PasswordResetController(
            PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ForgotPasswordResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        return ResponseEntity.ok(
                passwordResetService.forgotPassword(request));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ResetPasswordResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        return ResponseEntity.ok(
                passwordResetService.resetPassword(request));
    }
}