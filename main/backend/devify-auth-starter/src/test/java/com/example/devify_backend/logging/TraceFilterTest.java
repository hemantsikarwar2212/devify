package com.example.devify_backend.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class TraceFilterTest {

    private TraceFilter traceFilter;

    @BeforeEach
    void setUp() {
        traceFilter = new TraceFilter();
        MDC.clear();
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    @DisplayName("TraceFilter: generates traceId and spanId when no headers present, cleans MDC after request")
    void shouldGenerateTraceIdAndCleanMdc() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<String> mdcTraceId = new AtomicReference<>();
        AtomicReference<String> mdcSpanId = new AtomicReference<>();

        FilterChain filterChain = (req, res) -> {
            mdcTraceId.set(MDC.get(TraceFilter.TRACE_ID_KEY));
            mdcSpanId.set(MDC.get(TraceFilter.SPAN_ID_KEY));
        };

        traceFilter.doFilter(request, response, filterChain);

        assertNotNull(mdcTraceId.get(), "MDC traceId must be populated during request");
        assertNotNull(mdcSpanId.get(), "MDC spanId must be populated during request");
        assertNotNull(response.getHeader(TraceFilter.HEADER_REQUEST_ID));
        assertTrue(response.getHeader(TraceFilter.HEADER_TRACEPARENT).startsWith("00-"));

        assertNull(MDC.get(TraceFilter.TRACE_ID_KEY), "MDC must be cleared after filter finishes");
    }

    @Test
    @DisplayName("TraceFilter: parses incoming W3C traceparent header for OpenTelemetry")
    void shouldParseIncomingTraceparent() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(TraceFilter.HEADER_TRACEPARENT, "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<String> mdcTraceId = new AtomicReference<>();
        AtomicReference<String> mdcSpanId = new AtomicReference<>();

        FilterChain filterChain = (req, res) -> {
            mdcTraceId.set(MDC.get(TraceFilter.TRACE_ID_KEY));
            mdcSpanId.set(MDC.get(TraceFilter.SPAN_ID_KEY));
        };

        traceFilter.doFilter(request, response, filterChain);

        assertEquals("4bf92f3577b34da6a3ce929d0e0e4736", mdcTraceId.get());
        assertEquals("00f067aa0ba902b7", mdcSpanId.get());
        assertEquals("4bf92f3577b34da6a3ce929d0e0e4736", response.getHeader(TraceFilter.HEADER_REQUEST_ID));
    }
}
