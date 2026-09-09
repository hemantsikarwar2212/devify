package com.example.devify_backend.setup.controller;

import com.example.devify_backend.config.AppProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.web.bind.annotation.*;

import javax.sql.DataSource;
import java.io.File;
import java.io.FileWriter;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.*;

@RestController
@RequestMapping("/devify/api")
@ConditionalOnProperty(prefix = "devify.ui", name = "setup-enabled", havingValue = "true", matchIfMissing = true)
public class DevifySetupController {

    private final AppProperties appProperties;

    @Autowired(required = false)
    private DataSource dataSource;

    @Autowired(required = false)
    private Environment environment;

    @Autowired
    public DevifySetupController(AppProperties appProperties, @Autowired(required = false) Environment environment) {
        this.appProperties = appProperties;
        this.environment = environment;
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, Object> status = new LinkedHashMap<>();

        // Database status
        Map<String, Object> db = new HashMap<>();
        boolean dbConnected = false;
        String dbError = null;
        if (dataSource != null) {
            try (Connection conn = dataSource.getConnection()) {
                dbConnected = conn.isValid(2);
                db.put("productName", conn.getMetaData().getDatabaseProductName());
                db.put("url", conn.getMetaData().getURL());
            } catch (Exception e) {
                dbError = e.getMessage();
            }
        }
        db.put("connected", dbConnected);
        if (dbError != null) db.put("error", dbError);
        status.put("database", db);

        // Mail status
        Map<String, Object> mail = new HashMap<>();
        String mailHost = environment != null ? environment.getProperty("spring.mail.host") : null;
        String mailPort = environment != null ? environment.getProperty("spring.mail.port", "587") : "587";
        String mailFrom = appProperties.getMail() != null ? appProperties.getMail().getFrom() : "noreply@devify.com";

        mail.put("configured", mailHost != null && !mailHost.isBlank());
        mail.put("host", mailHost);
        mail.put("port", mailPort);
        mail.put("from", mailFrom);
        status.put("mail", mail);

        // OAuth status
        Map<String, Object> oauth = new HashMap<>();
        boolean oauthEnabled = appProperties.getOauth2() == null || appProperties.getOauth2().isEnabled();
        oauth.put("enabled", oauthEnabled);
        oauth.put("googleEnabled", appProperties.getOauth2() != null && appProperties.getOauth2().getGoogle() != null && appProperties.getOauth2().getGoogle().isEnabled());
        oauth.put("githubEnabled", appProperties.getOauth2() != null && appProperties.getOauth2().getGithub() != null && appProperties.getOauth2().getGithub().isEnabled());
        status.put("oauth", oauth);

        // App info
        status.put("appName", appProperties.getName() != null ? appProperties.getName() : "Devify");
        status.put("baseUrl", appProperties.getBaseUrl());
        status.put("frontendUrl", appProperties.getFrontendUrl());

        return ResponseEntity.ok(status);
    }

    @PostMapping("/test-db")
    public ResponseEntity<Map<String, Object>> testDatabase(@RequestBody Map<String, String> request) {
        String url = request.get("url");
        String username = request.get("username");
        String password = request.get("password");

        Map<String, Object> response = new HashMap<>();
        if (url == null || url.isBlank()) {
            response.put("success", false);
            response.put("error", "Database JDBC URL is required.");
            return ResponseEntity.badRequest().body(response);
        }

        long start = System.currentTimeMillis();
        try (Connection conn = DriverManager.getConnection(url, username, password)) {
            long latency = System.currentTimeMillis() - start;
            response.put("success", true);
            response.put("message", "Connected successfully to " + conn.getMetaData().getDatabaseProductName() + " in " + latency + "ms");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/test-mail")
    public ResponseEntity<Map<String, Object>> testMail(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        String host = (String) request.get("host");
        int port = request.get("port") instanceof Number ? ((Number) request.get("port")).intValue() : 587;
        String username = (String) request.get("username");
        String password = (String) request.get("password");
        String to = (String) request.get("to");
        String from = (String) request.getOrDefault("from", "noreply@devify.com");
        boolean auth = Boolean.parseBoolean(String.valueOf(request.getOrDefault("auth", "true")));
        boolean starttls = Boolean.parseBoolean(String.valueOf(request.getOrDefault("starttls", "true")));

        if (host == null || host.isBlank() || to == null || to.isBlank()) {
            response.put("success", false);
            response.put("error", "Host and recipient email ('to') are required.");
            return ResponseEntity.badRequest().body(response);
        }

        try {
            JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
            mailSender.setHost(host);
            mailSender.setPort(port);
            if (username != null && !username.isBlank()) mailSender.setUsername(username);
            if (password != null && !password.isBlank()) mailSender.setPassword(password);

            Properties props = mailSender.getJavaMailProperties();
            props.put("mail.smtp.auth", String.valueOf(auth));
            props.put("mail.smtp.starttls.enable", String.valueOf(starttls));
            props.put("mail.smtp.connectiontimeout", "5000");
            props.put("mail.smtp.timeout", "5000");

            var message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject("Devify SMTP Test Verification");
            helper.setText("<h3>Devify Mail Setup Successful!</h3><p>Your SMTP configuration is working correctly.</p>", true);

            mailSender.send(message);

            response.put("success", true);
            response.put("message", "Test email delivered successfully to " + to);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/generate-key")
    public ResponseEntity<Map<String, String>> generateKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return ResponseEntity.ok(Map.of("key", secret));
    }

    @PostMapping("/save-env")
    public ResponseEntity<Map<String, Object>> saveEnv(@RequestBody Map<String, String> request) {
        String envContent = request.get("content");
        Map<String, Object> response = new HashMap<>();

        if (envContent == null || envContent.isBlank()) {
            response.put("success", false);
            response.put("error", "Content is empty.");
            return ResponseEntity.badRequest().body(response);
        }

        try {
            File envFile = new File(".env");
            try (FileWriter writer = new FileWriter(envFile)) {
                writer.write(envContent);
            }
            response.put("success", true);
            response.put("message", "File .env saved successfully to " + envFile.getAbsolutePath());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Failed to write .env: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}
