package com.digitacourse.api.security;

import com.digitacourse.api.config.RateLimitProperties;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

@Service
public class RateLimitService {

    private final RateLimitProperties properties;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicLong blocked = new AtomicLong();
    private final AtomicLong allowed = new AtomicLong();
    private final AtomicLong operations = new AtomicLong();

    public RateLimitService(RateLimitProperties properties) {
        this.properties = properties;
    }

    public Decision acquire(String key, int limit, int windowSeconds) {
        if (!properties.isEnabled() || limit <= 0) {
            allowed.incrementAndGet();
            return new Decision(true, 0);
        }

        long now = System.currentTimeMillis();
        Window window = windows.compute(key, (ignored, current) -> {
            if (current == null || current.resetAtMillis() <= now) {
                return new Window(now + windowSeconds * 1000L, 1);
            }
            return new Window(current.resetAtMillis(), current.count() + 1);
        });

        cleanupIfNeeded(now);

        if (window.count() > limit) {
            blocked.incrementAndGet();
            long retryAfter = Math.max(1, (window.resetAtMillis() - now + 999) / 1000);
            return new Decision(false, retryAfter);
        }

        allowed.incrementAndGet();
        return new Decision(true, 0);
    }

    public Metrics metrics() {
        return new Metrics(allowed.get(), blocked.get());
    }

    public void reset() {
        windows.clear();
        allowed.set(0);
        blocked.set(0);
        operations.set(0);
    }

    private void cleanupIfNeeded(long now) {
        if (operations.incrementAndGet() % 512 != 0) {
            return;
        }
        Iterator<Map.Entry<String, Window>> iterator = windows.entrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getValue().resetAtMillis() <= now) {
                iterator.remove();
            }
        }
    }

    private record Window(long resetAtMillis, int count) {
    }

    public record Decision(boolean allowed, long retryAfterSeconds) {
    }

    public record Metrics(long allowed, long blocked) {
    }
}
