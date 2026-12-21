package com.agrms.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Bounded fixed-window per-IP rate limiter protecting /api/v1/auth/** endpoints.
 */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_TRACKED_KEYS = 5000;

    private final int maxRequests;
    private final long windowSeconds;
    private final boolean trustForwardedFor;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public AuthRateLimitFilter(int maxRequests, long windowSeconds) {
        this(maxRequests, windowSeconds, false);
    }

    @Autowired
    public AuthRateLimitFilter(
            @Value("${app.auth.rate-limit.max-requests:20}") int maxRequests,
            @Value("${app.auth.rate-limit.window-seconds:60}") long windowSeconds,
            @Value("${app.auth.rate-limit.trust-forwarded-for:false}") boolean trustForwardedFor) {
        this.maxRequests = Math.max(1, maxRequests);
        this.windowSeconds = Math.max(1, windowSeconds);
        this.trustForwardedFor = trustForwardedFor;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path == null || !path.startsWith("/api/v1/auth/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        long nowEpochSec = Instant.now().getEpochSecond();
        if (counters.size() > MAX_TRACKED_KEYS) {
            counters.entrySet().removeIf(e -> nowEpochSec - e.getValue().windowStartSec >= windowSeconds);
        }

        String clientKey = resolveClientIp(request);
        WindowCounter counter = counters.compute(clientKey, (key, existing) -> {
            if (existing == null || nowEpochSec - existing.windowStartSec >= windowSeconds) {
                return new WindowCounter(nowEpochSec, 1);
            }
            return new WindowCounter(existing.windowStartSec, existing.count + 1);
        });

        if (counter.count > maxRequests) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    "{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Too many authentication attempts. Please try again later.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String resolveClientIp(HttpServletRequest request) {
        if (trustForwardedFor) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    private record WindowCounter(long windowStartSec, int count) {}
}
