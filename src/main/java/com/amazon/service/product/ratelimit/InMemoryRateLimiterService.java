package com.amazon.service.product.ratelimit;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class InMemoryRateLimiterService implements RateLimiterService {

    private static class Entry {
        final AtomicInteger counter = new AtomicInteger(0);
        volatile long windowExpiresAt = 0L; // epoch seconds
    }

    private final Map<String, Entry> map = new ConcurrentHashMap<>();

    @Override
    public RateLimitResult tryAcquire(String key, int limit, int windowSeconds) {
        long now = Instant.now().getEpochSecond();
        Entry
                e = map.computeIfAbsent(key, k -> new Entry());
        synchronized (e) {
            if (e.windowExpiresAt <= now) {
                e.counter.set(0);
                e.windowExpiresAt = now + windowSeconds;
            }
            int current = e.counter.incrementAndGet();
            boolean allowed = current <= limit;
            int ttl = (int) Math.max(0, e.windowExpiresAt - now);
            return new RateLimitResult(allowed, current, ttl);
        }
    }
}

