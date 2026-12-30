package com.PassageAI.backend.security;

import com.PassageAI.backend.exception.ApiError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

/**
 * Sliding-window IP rate limiter protecting authentication endpoints against
 * brute-force login attempts, account-creation spam, and reset-email flooding.
 */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private record Rule(int maxRequests, Duration window) {
    }

    private static final Map<String, Rule> RULES = Map.of(
            "/api/auth/login", new Rule(10, Duration.ofMinutes(15)),
            "/api/auth/register", new Rule(6, Duration.ofHours(1)),
            "/api/auth/forgot-password", new Rule(5, Duration.ofMinutes(15)),
            "/api/auth/reset-password", new Rule(10, Duration.ofMinutes(15)));

    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final boolean enabled;
    private final ConcurrentHashMap<String, Deque<Instant>> buckets = new ConcurrentHashMap<>();

    @Autowired
    public AuthRateLimitFilter(
            ObjectMapper objectMapper,
            Clock clock,
            @Value("${app.security.auth-rate-limit-enabled:true}") boolean enabled) {
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.enabled = enabled;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!enabled || !"POST".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        Rule rule = RULES.get(request.getRequestURI());
        if (rule == null) {
            filterChain.doFilter(request, response);
            return;
        }

        Instant now = Instant.now(clock);
        String clientIp = extractClientIp(request);
        String key = request.getRequestURI() + "|" + clientIp;

        if (buckets.size() > 20_000) {
            buckets.clear();
        }

        Deque<Instant> timestamps = buckets.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        long retryAfterSeconds = 0;
        synchronized (timestamps) {
            Instant cutoff = now.minus(rule.window());
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.removeFirst();
            }
            if (timestamps.size() >= rule.maxRequests()) {
                Instant oldest = timestamps.peekFirst();
                long remaining = oldest == null
                        ? rule.window().toSeconds()
                        : Duration.between(now, oldest.plus(rule.window())).toSeconds();
                retryAfterSeconds = Math.max(1, remaining);
            } else {
                timestamps.addLast(now);
            }
        }

        if (retryAfterSeconds > 0) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            objectMapper.writeValue(response.getOutputStream(), ApiError.of(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many attempts. Please wait a few minutes and try again.",
                    request.getRequestURI()));
            return;
        }

        filterChain.doFilter(request, response);
    }

    static String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma >= 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }
}
