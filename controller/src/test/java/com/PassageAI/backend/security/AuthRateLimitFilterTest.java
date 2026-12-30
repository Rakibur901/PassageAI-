package com.PassageAI.backend.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;

class AuthRateLimitFilterTest {

    @Test
    void blocksExcessiveLoginAttemptsFromSameIpWith429() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-30T15:00:00Z"), ZoneOffset.UTC);
        AuthRateLimitFilter filter = new AuthRateLimitFilter(new ObjectMapper(), clock, true);

        for (int attempt = 1; attempt <= 10; attempt++) {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
            request.addHeader("X-Forwarded-For", "203.0.113.10");
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, new MockFilterChain());
            assertThat(response.getStatus()).isEqualTo(200);
        }

        MockHttpServletRequest blockedRequest = new MockHttpServletRequest("POST", "/api/auth/login");
        blockedRequest.addHeader("X-Forwarded-For", "203.0.113.10");
        MockHttpServletResponse blockedResponse = new MockHttpServletResponse();
        filter.doFilter(blockedRequest, blockedResponse, new MockFilterChain());

        assertThat(blockedResponse.getStatus()).isEqualTo(429);
        assertThat(blockedResponse.getHeader("Retry-After")).isNotBlank();
        assertThat(blockedResponse.getContentAsString()).contains("Too many attempts");
    }

    @Test
    void isolatesRateLimitsAcrossDifferentIps() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-30T15:00:00Z"), ZoneOffset.UTC);
        AuthRateLimitFilter filter = new AuthRateLimitFilter(new ObjectMapper(), clock, true);

        for (int attempt = 1; attempt <= 5; attempt++) {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/forgot-password");
            request.setRemoteAddr("198.51.100.1");
            filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        }

        MockHttpServletRequest otherIpRequest = new MockHttpServletRequest("POST", "/api/auth/forgot-password");
        otherIpRequest.setRemoteAddr("198.51.100.2");
        MockHttpServletResponse otherIpResponse = new MockHttpServletResponse();
        filter.doFilter(otherIpRequest, otherIpResponse, new MockFilterChain());

        assertThat(otherIpResponse.getStatus()).isEqualTo(200);
    }
}
