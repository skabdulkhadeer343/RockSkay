package com.rockskay.backend.infrastructure.security.ratelimit;

import com.rockskay.backend.infrastructure.config.AppProperties;
import com.rockskay.backend.infrastructure.redis.RedisService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimitFilterTest {

    @Mock private RedisService redisService;
    @Mock private FilterChain filterChain;

    private AppProperties appProperties;
    private RateLimitFilter filter;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getRateLimit().setAuthMaxRequests(2);
        appProperties.getRateLimit().setAuthWindow(Duration.ofMinutes(1));
        filter = new RateLimitFilter(redisService, appProperties);
    }

    @Test
    void doFilter_allowsWithinLimitAndSetsHeaders() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        req.setServletPath("/api/v1/auth/login");
        req.setRemoteAddr("127.0.0.1");
        MockHttpServletResponse res = new MockHttpServletResponse();

        when(redisService.incrementWithExpiry(eq("ratelimit:auth:ip:127.0.0.1"), eq(Duration.ofMinutes(1))))
                .thenReturn(1L);

        filter.doFilter(req, res, filterChain);

        assertEquals(200, res.getStatus());
        assertEquals("2", res.getHeader("X-RateLimit-Limit"));
        assertEquals("1", res.getHeader("X-RateLimit-Remaining"));
        verify(filterChain).doFilter(req, res);
    }

    @Test
    void doFilter_returns429WhenLimitExceeded() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        req.setServletPath("/api/v1/auth/login");
        req.addHeader("X-Forwarded-For", "203.0.113.10, 10.0.0.1");
        MockHttpServletResponse res = new MockHttpServletResponse();

        when(redisService.incrementWithExpiry(eq("ratelimit:auth:ip:203.0.113.10"), eq(Duration.ofMinutes(1))))
                .thenReturn(3L);
        when(redisService.getTtl("ratelimit:auth:ip:203.0.113.10")).thenReturn(42L);

        filter.doFilter(req, res, filterChain);

        assertEquals(429, res.getStatus());
        assertEquals("42", res.getHeader("Retry-After"));
        assertEquals("0", res.getHeader("X-RateLimit-Remaining"));
        assertTrue(res.getContentAsString().contains("Too many requests"));
        verify(filterChain, never()).doFilter(req, res);
    }

    @Test
    void doFilter_skipsNonApiPathsAndOptions() throws Exception {
        MockHttpServletRequest swaggerReq = new MockHttpServletRequest("GET", "/swagger-ui.html");
        swaggerReq.setServletPath("/swagger-ui.html");
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(swaggerReq, res, filterChain);
        verify(redisService, never()).incrementWithExpiry(anyString(), any());
        verify(filterChain).doFilter(swaggerReq, res);
    }
}
