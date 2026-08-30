package com.example.devify_backend.consumer;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class ConsumerController {

    @GetMapping("/api/public/products")
    public List<String> getPublicProducts() {
        return List.of("Laptop Pro", "Noise Cancelling Headphones", "Developer Keyboard");
    }

    @GetMapping("/api/profile")
    public Map<String, Object> getUserProfile(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return Map.of("error", "Anonymous user");
        }
        return Map.of(
            "email", userDetails.getUsername(),
            "authorities", userDetails.getAuthorities()
        );
    }

    @GetMapping("/api/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> getAdminDashboard() {
        return Map.of("message", "Welcome Admin to the Devify Secure Console");
    }
}
