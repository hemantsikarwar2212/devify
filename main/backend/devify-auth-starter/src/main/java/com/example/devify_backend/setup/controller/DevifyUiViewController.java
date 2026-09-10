package com.example.devify_backend.setup.controller;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@ConditionalOnProperty(prefix = "devify.ui", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DevifyUiViewController {

    @GetMapping({"/devify", "/devify/setup"})
    public String setupPage() {
        return "forward:/devify/index.html";
    }

    @GetMapping("/auth/login")
    public String loginPage() {
        return "forward:/auth/login.html";
    }

    @GetMapping("/auth/register")
    public String registerPage() {
        return "forward:/auth/register.html";
    }

    @GetMapping(value = "/auth/verify", params = "!token")
    public String verifyPage() {
        return "forward:/auth/verify.html";
    }

    @GetMapping("/auth/forgot-password")
    public String forgotPasswordPage() {
        return "forward:/auth/forgot-password.html";
    }

    @GetMapping("/auth/reset-password")
    public String resetPasswordPage() {
        return "forward:/auth/reset-password.html";
    }

    @GetMapping("/auth/success")
    public String successPage() {
        return "forward:/auth/success.html";
    }
}
