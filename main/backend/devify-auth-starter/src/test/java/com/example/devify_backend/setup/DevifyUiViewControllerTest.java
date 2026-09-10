package com.example.devify_backend.setup;

import com.example.devify_backend.setup.controller.DevifyUiViewController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DevifyUiViewControllerTest {

    private final DevifyUiViewController controller = new DevifyUiViewController();

    @Test
    @DisplayName("setupPage: Should forward to /devify/index.html")
    void setupPage_ShouldForwardToIndex() {
        assertEquals("forward:/devify/index.html", controller.setupPage());
    }

    @Test
    @DisplayName("loginPage: Should forward to /auth/login.html")
    void loginPage_ShouldForwardToLogin() {
        assertEquals("forward:/auth/login.html", controller.loginPage());
    }

    @Test
    @DisplayName("registerPage: Should forward to /auth/register.html")
    void registerPage_ShouldForwardToRegister() {
        assertEquals("forward:/auth/register.html", controller.registerPage());
    }

    @Test
    @DisplayName("verifyPage: Should forward to /auth/verify.html")
    void verifyPage_ShouldForwardToVerify() {
        assertEquals("forward:/auth/verify.html", controller.verifyPage());
    }

    @Test
    @DisplayName("forgotPasswordPage: Should forward to /auth/forgot-password.html")
    void forgotPasswordPage_ShouldForwardToForgotPassword() {
        assertEquals("forward:/auth/forgot-password.html", controller.forgotPasswordPage());
    }

    @Test
    @DisplayName("resetPasswordPage: Should forward to /auth/reset-password.html")
    void resetPasswordPage_ShouldForwardToResetPassword() {
        assertEquals("forward:/auth/reset-password.html", controller.resetPasswordPage());
    }

    @Test
    @DisplayName("successPage: Should forward to /auth/success.html")
    void successPage_ShouldForwardToSuccess() {
        assertEquals("forward:/auth/success.html", controller.successPage());
    }
}
