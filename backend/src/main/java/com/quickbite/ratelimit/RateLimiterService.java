package com.quickbite.ratelimit;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimiterService {

    private static class Counter {
        long windowStart;
        int count;
        Counter(long windowStart, int count) { this.windowStart = windowStart; this.count = count; }
    }

    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    public boolean allow(String key, int limit, long windowMillis) {
        long now = System.currentTimeMillis();
        long windowStart = now / windowMillis * windowMillis; // align to window boundary
        Counter updated = counters.compute(key, (k, existing) -> {
            if (existing == null || existing.windowStart != windowStart) {
                return new Counter(windowStart, 1);
            }
            if (existing.count >= limit) {
                return existing; // at limit
            }
            existing.count += 1;
            return existing;
        });
        return updated.count <= limit;
    }

    public long secondsUntilWindowReset(long windowMillis) {
        long now = System.currentTimeMillis();
        long end = ((now / windowMillis) * windowMillis) + windowMillis;
        return Math.max(1, (end - now) / 1000);
    }
}
