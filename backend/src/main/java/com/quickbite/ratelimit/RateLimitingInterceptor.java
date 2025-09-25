package com.quickbite.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class RateLimitingInterceptor implements HandlerInterceptor {

    private final RateLimiterService rateLimiterService;

    // limits (could be externalized later)
    private static final int LOGIN_LIMIT = 5; // per minute
    private static final int PRODUCTS_LIMIT = 60; // per minute
    private static final long WINDOW = 60_000L;

    public RateLimitingInterceptor(RateLimiterService rateLimiterService) {
        this.rateLimiterService = rateLimiterService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        String ip = clientIp(request);

        if ("/auth/login".equals(path) && "POST".equalsIgnoreCase(method)) {
            enforce("LOGIN:" + ip, LOGIN_LIMIT, response);
        } else if ("/products".equals(path) && "GET".equalsIgnoreCase(method)) {
            enforce("PRODUCTS_LIST:" + ip, PRODUCTS_LIMIT, response);
        }
        return true;
    }

    private void enforce(String key, int limit, HttpServletResponse response) {
        boolean allowed = rateLimiterService.allow(key, limit, WINDOW);
        if (!allowed) {
            long retry = rateLimiterService.secondsUntilWindowReset(WINDOW);
            throw new RateLimitExceededException("Rate limit exceeded", retry);
        }
    }

    private String clientIp(HttpServletRequest request) {
        String h = request.getHeader("X-Forwarded-For");
        if (h != null && !h.isBlank()) {
            int comma = h.indexOf(',');
            return comma > -1 ? h.substring(0, comma).trim() : h.trim();
        }
        return request.getRemoteAddr();
    }
}
