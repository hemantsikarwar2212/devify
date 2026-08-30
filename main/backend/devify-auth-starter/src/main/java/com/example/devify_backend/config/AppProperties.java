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
    private String name;
    private String baseUrl;
    private String frontendUrl;

    private final Security security = new Security();
    private final Mail mail = new Mail();
    private final Jwt jwt = new Jwt();
    private final Verification verification = new Verification();
    private final PasswordReset passwordReset = new PasswordReset();
    private final Oauth2 oauth2 = new Oauth2();

    @Getter
    @Setter
    public static class Security {
        private java.util.List<String> publicPaths = new java.util.ArrayList<>();
    }

    @Getter
    @Setter
    public static class Mail {
        private String from;
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private String issuer;
        private Duration accessExpiration;
        private Duration refreshExpiration;
    }

    @Getter
    @Setter
    public static class Verification {
        private Duration expiration;
    }

    @Getter
    @Setter
    public static class PasswordReset {
        private Duration expiration;
    }

    @Getter
    @Setter
    public static class Oauth2 {
        private boolean enabled;
        private String authorizedRedirectUri;
    }
}
