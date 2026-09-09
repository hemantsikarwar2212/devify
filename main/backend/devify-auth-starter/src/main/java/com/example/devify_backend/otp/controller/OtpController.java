package com.example.devify_backend.otp.controller;

import com.example.devify_backend.otp.dto.OtpResponse;
import com.example.devify_backend.otp.dto.ResendOtpRequest;
import com.example.devify_backend.otp.dto.ResetPasswordOtpRequest;
import com.example.devify_backend.otp.dto.VerifyOtpRequest;
import com.example.devify_backend.otp.service.OtpService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class OtpController {

    private final OtpService otpService;

    public OtpController(OtpService otpService) {
        this.otpService = otpService;
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<OtpResponse> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return ResponseEntity.ok(otpService.verifyEmailOtp(request.email(), request.otp()));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<OtpResponse> resendOtp(@Valid @RequestBody ResendOtpRequest request) {
        return ResponseEntity.ok(otpService.resendVerificationOtp(request.email()));
    }

    @PostMapping("/reset-password-otp")
    public ResponseEntity<OtpResponse> resetPasswordOtp(@Valid @RequestBody ResetPasswordOtpRequest request) {
        return ResponseEntity.ok(otpService.resetPasswordWithOtp(request));
    }
}
