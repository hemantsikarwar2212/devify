package com.example.devify_backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "devify")
@Getter
@Setter
public class AppProperties {

    private boolean enabled = true;
    private String name = "Devify";
    private String baseUrl = "http://localhost:8080";
    private String frontendUrl = "http://localhost:5173";

    private final Security security = new Security();
    private final Mail mail = new Mail();
    private final Jwt jwt = new Jwt();
    private final Verification verification = new Verification();
    private final PasswordReset passwordReset = new PasswordReset();
    private final Oauth2 oauth2 = new Oauth2();
    private final Observability observability = new Observability();
    private final Loki loki = new Loki();
    private final Admin admin = new Admin();
    private final Cors cors = new Cors();
    private final RateLimit rateLimit = new RateLimit();
    private final Cleanup cleanup = new Cleanup();

    @Getter
    @Setter
    public static class Cleanup {
        private boolean enabled = true;
        private String cron = "0 0 3 * * ?";
    }

    @Getter
    @Setter
    public static class RateLimit {
        private boolean enabled = true;
        private int maxRequests = 10;
        private int windowSeconds = 60;
    }

    @Getter
    @Setter
    public static class Cors {
        private boolean enabled = true;
        private java.util.List<String> allowedOrigins = new java.util.ArrayList<>(java.util.List.of(
            "http://localhost:3000",
            "http://localhost:5173",
            "http://localhost:8080",
            "http://localhost:8082"
        ));
        private java.util.List<String> allowedMethods = new java.util.ArrayList<>(java.util.List.of(
            "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"
        ));
        private java.util.List<String> allowedHeaders = new java.util.ArrayList<>(java.util.List.of(
            "*"
        ));
        private boolean allowCredentials = true;
        private long maxAge = 3600L;
    }

    @Getter
    @Setter
    public static class Admin {
        private String email;
        private String password;
        private String name = "Devify Admin";
    }

    @Getter
    @Setter
    public static class Security {
        private java.util.List<String> publicPaths = new java.util.ArrayList<>();
    }

    @Getter
    @Setter
    public static class Mail {
        private String from = "noreply@devify.com";
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private String issuer = "Devify";
        private Duration accessExpiration = Duration.ofMinutes(15);
        private Duration refreshExpiration = Duration.ofDays(15);
    }

    @Getter
    @Setter
    public static class Verification {
        private Duration expiration = Duration.ofHours(24);
    }

    @Getter
    @Setter
    public static class PasswordReset {
        private Duration expiration = Duration.ofMinutes(15);
    }

    @Getter
    @Setter
    public static class Oauth2 {
        private boolean enabled = true;
        private String authorizedRedirectUri = "http://localhost:5173/oauth2/redirect";
        private final Provider google = new Provider();
        private final Provider github = new Provider();

        @Getter
        @Setter
        public static class Provider {
            private boolean enabled = true;
        }
    }

    @Getter
    @Setter
    public static class Observability {
        private String provider = "stdout";
        private String url;
        private String user;
        private String token;
    }

    @Getter
    @Setter
    public static class Loki {
        private String url;
        private String user;
        private String token;
    }
}
