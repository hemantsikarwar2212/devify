package com.example.devify_backend.security.ratelimit;

import com.example.devify_backend.config.AppProperties;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RateLimitFilterTest {

    private RateLimitFilter rateLimitFilter;
    private AppProperties appProperties;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getRateLimit().setEnabled(true);
        appProperties.getRateLimit().setMaxRequests(2);
        appProperties.getRateLimit().setWindowSeconds(60);
        rateLimitFilter = new RateLimitFilter(appProperties);
    }

    @Test
    @DisplayName("RateLimit: Should allow requests within limit and return 429 when exceeded")
    void shouldAllowWithinLimitAndRejectWhenExceeded() throws Exception {
        FilterChain chain = mock(FilterChain.class);

        // Request 1: Allowed
        MockHttpServletRequest req1 = new MockHttpServletRequest("POST", "/auth/login");
        req1.setRemoteAddr("192.168.1.100");
        MockHttpServletResponse res1 = new MockHttpServletResponse();
        rateLimitFilter.doFilter(req1, res1, chain);
        assertEquals(200, res1.getStatus());
        assertEquals("1", res1.getHeader("X-RateLimit-Remaining"));
        verify(chain, times(1)).doFilter(req1, res1);

        // Request 2: Allowed
        MockHttpServletRequest req2 = new MockHttpServletRequest("POST", "/auth/login");
        req2.setRemoteAddr("192.168.1.100");
        MockHttpServletResponse res2 = new MockHttpServletResponse();
        rateLimitFilter.doFilter(req2, res2, chain);
        assertEquals(200, res2.getStatus());
        assertEquals("0", res2.getHeader("X-RateLimit-Remaining"));
        verify(chain, times(1)).doFilter(req2, res2);

        // Request 3: Blocked (Limit = 2)
        MockHttpServletRequest req3 = new MockHttpServletRequest("POST", "/auth/login");
        req3.setRemoteAddr("192.168.1.100");
        MockHttpServletResponse res3 = new MockHttpServletResponse();
        rateLimitFilter.doFilter(req3, res3, chain);
        assertEquals(429, res3.getStatus());
        assertNotNull(res3.getHeader("Retry-After"));
        assertTrue(res3.getContentAsString().contains("Too many requests"));
        verify(chain, times(0)).doFilter(req3, res3);

        // Request from different IP: Allowed
        MockHttpServletRequest reqOther = new MockHttpServletRequest("POST", "/auth/login");
        reqOther.setRemoteAddr("192.168.1.200");
        MockHttpServletResponse resOther = new MockHttpServletResponse();
        rateLimitFilter.doFilter(reqOther, resOther, chain);
        assertEquals(200, resOther.getStatus());
        verify(chain, times(1)).doFilter(reqOther, resOther);
    }

    @Test
    @DisplayName("RateLimit: Should rate limit OTP and reset password endpoints")
    void shouldRateLimitOtpAndResetEndpoints() throws Exception {
        FilterChain chain = mock(FilterChain.class);
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/verify-otp");
        req.setRemoteAddr("10.0.0.5");
        MockHttpServletResponse res = new MockHttpServletResponse();

        for (int i = 0; i < 2; i++) {
            rateLimitFilter.doFilter(req, res, chain);
        }
        assertEquals(200, res.getStatus());

        MockHttpServletResponse blocked = new MockHttpServletResponse();
        rateLimitFilter.doFilter(req, blocked, chain);
        assertEquals(429, blocked.getStatus());
    }
}
