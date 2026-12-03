package com.digitacourse.api.security;

import com.digitacourse.api.config.RateLimitProperties;
import com.digitacourse.api.web.RateLimitExceededException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class LoginThrottleService {

    private final RateLimitService rateLimitService;
    private final RateLimitProperties properties;
    private final Map<String, FailureState> failures = new ConcurrentHashMap<>();

    public LoginThrottleService(
            RateLimitProperties properties, RateLimitService rateLimitService) {
        this.properties = properties;
        this.rateLimitService = rateLimitService;
    }

    public void check(String email, String ip) {
        if (!properties.isEnabled()) {
            return;
        }
        FailureState state = failures.get(key(email, ip));
        if (state == null || state.blockedUntil() == null) {
            return;
        }
        Instant now = Instant.now();
        if (state.blockedUntil().isAfter(now)) {
            long seconds = Math.max(1, state.blockedUntil().getEpochSecond() - now.getEpochSecond());
            throw new RateLimitExceededException(
                    "Muitas tentativas de login. Aguarde antes de tentar novamente.", seconds);
        }
        if (state.windowStartedAt().plusSeconds(properties.getLoginFailureWindowSeconds()).isBefore(now)) {
            failures.remove(key(email, ip));
        }
    }

    /**
     * Limita tentativas por conta independentemente do IP. O backoff por
     * e-mail + IP continua sendo aplicado separadamente.
     */
    public void checkAccountAttempt(String email) {
        if (!properties.isEnabled()) {
            return;
        }
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        RateLimitService.Decision decision = rateLimitService.acquire(
                "login:account:" + normalized,
                properties.getLoginPerAccount(),
                properties.getWindowSeconds());
        if (!decision.allowed()) {
            throw new RateLimitExceededException(
                    "Muitas tentativas de login para esta conta. Aguarde antes de tentar novamente.",
                    decision.retryAfterSeconds());
        }
    }

    public void recordFailure(String email, String ip) {
        if (!properties.isEnabled()) {
            return;
        }
        Instant now = Instant.now();
        failures.compute(key(email, ip), (ignored, current) -> {
            int count = 1;
            int level = 0;
            Instant windowStart = now;
            if (current != null
                    && current.windowStartedAt()
                            .plusSeconds(properties.getLoginFailureWindowSeconds())
                            .isAfter(now)) {
                count = current.count() + 1;
                level = current.level();
                windowStart = current.windowStartedAt();
            }

            if (count >= properties.getLoginFailureThreshold()) {
                List<Integer> backoff = properties.getLoginBackoffSeconds();
                int seconds = backoff.isEmpty()
                        ? 30
                        : backoff.get(Math.min(level, backoff.size() - 1));
                return new FailureState(
                        count,
                        windowStart,
                        now.plusSeconds(seconds),
                        level + 1);
            }
            return new FailureState(count, windowStart, null, level);
        });
    }

    public void recordSuccess(String email, String ip) {
        failures.remove(key(email, ip));
    }

    public void reset() {
        failures.clear();
    }

    private String key(String email, String ip) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return normalized + "|" + (ip == null ? "" : ip);
    }

    private record FailureState(
            int count,
            Instant windowStartedAt,
            Instant blockedUntil,
            int level) {
    }
}
