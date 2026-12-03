package com.digitacourse.api.security;

import com.digitacourse.api.config.RateLimitProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    private final RateLimitService rateLimitService;
    private final RateLimitProperties properties;
    private final ClientIpResolver ipResolver;

    public RateLimitFilter(
            RateLimitService rateLimitService,
            RateLimitProperties properties,
            ClientIpResolver ipResolver) {
        this.rateLimitService = rateLimitService;
        this.properties = properties;
        this.ipResolver = ipResolver;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (!properties.isEnabled() || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        int limit = limitFor(request);
        if (limit <= 0) {
            filterChain.doFilter(request, response);
            return;
        }

        String ip = ipResolver.resolve(request);
        String key = "http:" + request.getRequestURI() + ":" + ip;
        RateLimitService.Decision decision = rateLimitService.acquire(
                key, limit, properties.getWindowSeconds());

        if (!decision.allowed()) {
            log.warn(
                    "rate_limit_block path={} ip={} retryAfter={}s",
                    request.getRequestURI(),
                    ip,
                    decision.retryAfterSeconds());
            response.setStatus(429);
            response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(decision.retryAfterSeconds()));
            response.setHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("""
                    {"status":429,"message":"Muitas solicitações. Aguarde antes de tentar novamente.","retryAfterSeconds":%d}
                    """.formatted(decision.retryAfterSeconds()));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private int limitFor(HttpServletRequest request) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return 0;
        }
        return switch (request.getRequestURI()) {
            case "/api/auth/login" -> properties.getLoginPerIp();
            case "/api/auth/signup" -> properties.getSignupPerIp();
            case "/api/auth/forgot-password" -> properties.getForgotPerIp();
            case "/api/auth/reset-password" -> properties.getResetPerIp();
            case "/api/auth/verify-email" -> properties.getVerifyPerIp();
            case "/api/auth/verify-email/resend" -> properties.getVerifyPerIp();
            case "/api/me/verify-email/resend" -> properties.getVerifyPerIp();
            case "/api/auth/demo" -> properties.getDemoPerIp();
            case "/api/me/restore-demo" -> properties.getDemoPerIp();
            case "/api/auth/refresh" -> properties.getRefreshPerIp();
            default -> 0;
        };
    }
}
