package com.amazon.service.product.ratelimit;

import lombok.Getter;

public interface RateLimiterService {
    RateLimitResult tryAcquire(String key, int limit, int windowSeconds) throws Exception;
}

record RateLimitResult(boolean allowed, int current, int ttlSeconds) {
}

