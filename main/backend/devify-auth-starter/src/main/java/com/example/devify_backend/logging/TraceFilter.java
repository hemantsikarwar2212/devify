package com.example.devify_backend.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

// ponytail: in-memory MDC tracing without opentelemetry-sdk jar, add opentelemetry-sdk if exporting spans to OTLP collector
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceFilter extends OncePerRequestFilter {

    public static final String TRACE_ID_KEY = "traceId";
    public static final String SPAN_ID_KEY = "spanId";
    public static final String REQUEST_ID_KEY = "requestId";
    public static final String HEADER_REQUEST_ID = "X-Request-ID";
    public static final String HEADER_TRACEPARENT = "traceparent";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String traceId = null;
        String spanId = null;

        // 1. W3C OpenTelemetry traceparent: 00-<trace_id>-<span_id>-<flags>
        String traceparent = request.getHeader(HEADER_TRACEPARENT);
        if (traceparent != null && traceparent.startsWith("00-")) {
            String[] parts = traceparent.split("-");
            if (parts.length >= 3) {
                traceId = parts[1];
                spanId = parts[2];
            }
        }

        // 2. Fallback to X-Request-ID or generate W3C compatible 128-bit hex traceId
        if (traceId == null) {
            String headerReqId = request.getHeader(HEADER_REQUEST_ID);
            traceId = (headerReqId != null && !headerReqId.isBlank())
                    ? headerReqId
                    : UUID.randomUUID().toString().replace("-", "");
        }
        if (spanId == null) {
            spanId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }

        MDC.put(TRACE_ID_KEY, traceId);
        MDC.put(SPAN_ID_KEY, spanId);
        MDC.put(REQUEST_ID_KEY, traceId);

        response.setHeader(HEADER_REQUEST_ID, traceId);
        response.setHeader(HEADER_TRACEPARENT, "00-" + traceId + "-" + spanId + "-01");

        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(TRACE_ID_KEY);
            MDC.remove(SPAN_ID_KEY);
            MDC.remove(REQUEST_ID_KEY);
            MDC.remove("user");
        }
    }
}
