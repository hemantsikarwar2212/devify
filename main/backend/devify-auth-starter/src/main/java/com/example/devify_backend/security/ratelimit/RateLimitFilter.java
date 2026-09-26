package com.example.devify_backend.security.ratelimit;

import com.example.devify_backend.config.AppProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// ponytail: in-memory sliding window, per-IP tracking; use Redis or Bucket4j if clustering across multiple instances
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RateLimitFilter extends OncePerRequestFilter {

    private final AppProperties appProperties;
    private final Map<String, ClientWindow> clientWindows = new ConcurrentHashMap<>();

    private static final Set<String> RATE_LIMITED_PATHS = Set.of(
            "/auth/login",
            "/api/auth/login",
            "/auth/register",
            "/api/auth/register",
            "/users",
            "/auth/forgot-password",
            "/auth/resend-verification",
            "/auth/verify",
            "/auth/reset-password",
            "/api/auth/verify-otp",
            "/api/auth/resend-otp",
            "/api/auth/reset-password-otp",
            "/auth/change-password"
    );

    public RateLimitFilter() {
        this.appProperties = new AppProperties();
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public RateLimitFilter(AppProperties appProperties) {
        this.appProperties = appProperties != null ? appProperties : new AppProperties();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        if (appProperties == null || appProperties.getRateLimit() == null || !appProperties.getRateLimit().isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        if (!isRateLimitedPath(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        int maxRequests = appProperties.getRateLimit().getMaxRequests();
        long windowMillis = appProperties.getRateLimit().getWindowSeconds() * 1000L;
        String clientIp = resolveClientIp(request);

        long now = System.currentTimeMillis();
        pruneIfNecessary(now, windowMillis);

        ClientWindow window = clientWindows.compute(clientIp, (key, existing) -> {
            if (existing == null || (now - existing.windowStart) > windowMillis) {
                return new ClientWindow(now, 1);
            }
            existing.requestCount++;
            return existing;
        });

        int remaining = Math.max(0, maxRequests - window.requestCount);
        response.setHeader("X-RateLimit-Limit", String.valueOf(maxRequests));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));

        if (window.requestCount > maxRequests) {
            long retryAfterSeconds = Math.max(1, (windowMillis - (now - window.windowStart)) / 1000);
            response.setStatus(429);
            response.setContentType("application/json");
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.getWriter().write(String.format(
                    "{\"status\":429,\"message\":\"Too many requests. Please try again in %d seconds.\",\"retryAfter\":%d}",
                    retryAfterSeconds, retryAfterSeconds
            ));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isRateLimitedPath(String path) {
        return RATE_LIMITED_PATHS.stream().anyMatch(path::startsWith);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    private void pruneIfNecessary(long now, long windowMillis) {
        if (clientWindows.size() > 5000) {
            clientWindows.entrySet().removeIf(entry -> (now - entry.getValue().windowStart) > windowMillis);
        }
    }

    static class ClientWindow {
        long windowStart;
        int requestCount;

        ClientWindow(long windowStart, int requestCount) {
            this.windowStart = windowStart;
            this.requestCount = requestCount;
        }
    }
}
