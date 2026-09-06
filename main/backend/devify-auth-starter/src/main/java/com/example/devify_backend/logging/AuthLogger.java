package com.example.devify_backend.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

// ponytail: logfmt text format natively indexed by Grafana Loki, add json-encoder if SIEM requires JSON payloads
@Component
public class AuthLogger {

    private static final Logger log = LoggerFactory.getLogger("devify.auth.audit");

    public void bindUser(String email) {
        if (email != null) {
            MDC.put("user", email);
        }
    }

    public void loginSuccess(String email, String provider, String ip) {
        bindUser(email);
        log.info("event=LOGIN_SUCCESS user=\"{}\" provider=\"{}\" ip=\"{}\"", email, provider, sanitizeIp(ip));
    }

    public void loginFailure(String email, String reason, String ip) {
        log.warn("event=LOGIN_FAILURE user=\"{}\" reason=\"{}\" ip=\"{}\"", email, reason, sanitizeIp(ip));
    }

    public void tokenRefreshed(String email, String ip) {
        bindUser(email);
        log.info("event=TOKEN_REFRESH user=\"{}\" ip=\"{}\"", email, sanitizeIp(ip));
    }

    public void logout(String email, String ip) {
        log.info("event=LOGOUT user=\"{}\" ip=\"{}\"", email, sanitizeIp(ip));
    }

    public void registered(String email, String ip) {
        bindUser(email);
        log.info("event=USER_REGISTERED user=\"{}\" ip=\"{}\"", email, sanitizeIp(ip));
    }

    public void passwordResetRequested(String email, String ip) {
        log.info("event=PASSWORD_RESET_REQUESTED user=\"{}\" ip=\"{}\"", email, sanitizeIp(ip));
    }

    public void passwordResetCompleted(String email, String ip) {
        log.info("event=PASSWORD_RESET_COMPLETED user=\"{}\" ip=\"{}\"", email, sanitizeIp(ip));
    }

    public void emailVerified(String email, String ip) {
        bindUser(email);
        log.info("event=EMAIL_VERIFIED user=\"{}\" ip=\"{}\"", email, sanitizeIp(ip));
    }

    private String sanitizeIp(String ip) {
        return (ip == null || ip.isBlank()) ? "unknown" : ip;
    }
}
