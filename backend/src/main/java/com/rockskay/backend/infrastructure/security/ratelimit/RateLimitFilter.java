package com.rockskay.backend.infrastructure.security.ratelimit;

import com.rockskay.backend.common.constants.ApiEndpoints;
import com.rockskay.backend.infrastructure.config.AppProperties;
import com.rockskay.backend.infrastructure.redis.RedisKeys;
import com.rockskay.backend.infrastructure.redis.RedisService;
import com.rockskay.backend.infrastructure.security.user.CustomUserDetails;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final RedisService redisService;
    private final AppProperties appProperties;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!appProperties.getRateLimit().isEnabled()) {
            return true;
        }
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getServletPath();
        return !path.startsWith(ApiEndpoints.API_V1 + "/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        RateLimitRule rule = resolveRule(request.getServletPath());
        String subject = resolveSubject(request, rule.tier());
        String key = RedisKeys.apiRateLimit(rule.tier(), subject);

        Long count = redisService.incrementWithExpiry(key, rule.window());
        long currentCount = count != null ? count : 1L;
        long remaining = Math.max(0L, rule.maxRequests() - currentCount);

        response.setHeader("X-RateLimit-Limit", String.valueOf(rule.maxRequests()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));

        if (currentCount > rule.maxRequests()) {
            Long ttl = redisService.getTtl(key);
            long retryAfterSeconds = (ttl != null && ttl > 0) ? ttl : rule.window().toSeconds();

            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.getWriter().write(
                    "{\"success\":false,\"status\":429,"
                            + "\"message\":\"Too many requests. Please try again later.\","
                            + "\"errors\":[],"
                            + "\"timestamp\":\"" + Instant.now() + "\"}"
            );
            return;
        }

        filterChain.doFilter(request, response);
    }

    private RateLimitRule resolveRule(String path) {
        AppProperties.RateLimit cfg = appProperties.getRateLimit();
        if (path.startsWith(ApiEndpoints.AUTH + "/")) {
            return new RateLimitRule("auth", cfg.getAuthMaxRequests(), cfg.getAuthWindow());
        }
        if (path.equals(ApiEndpoints.PROFILES + "/me/resumes/upload")) {
            return new RateLimitRule("upload", cfg.getUploadMaxRequests(), cfg.getUploadWindow());
        }
        return new RateLimitRule("general", cfg.getGeneralMaxRequests(), cfg.getGeneralWindow());
    }

    private String resolveSubject(HttpServletRequest request, String tier) {
        if (!"auth".equals(tier)) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof CustomUserDetails userDetails
                    && userDetails.getUserId() != null) {
                return "user:" + userDetails.getUserId();
            }
        }
        return "ip:" + extractClientIp(request);
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String remoteAddr = request.getRemoteAddr();
        return (remoteAddr == null || remoteAddr.isBlank()) ? "unknown" : remoteAddr;
    }

    private record RateLimitRule(String tier, long maxRequests, Duration window) {}
}
