package com.amazon.service.product.ratelimit;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Service
public class RedisRateLimiterService implements RateLimiterService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final DefaultRedisScript<List> redisScript;

    public RedisRateLimiterService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
        // load Lua from classpath
        this.redisScript = new DefaultRedisScript<>();
        this.redisScript.setScriptText(loadScript());
        this.redisScript.setResultType(List.class);
    }

    private String loadScript() {
        try (var is = new ClassPathResource("lua/rate_limiter.lua").getInputStream()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Unable to load Lua script from classpath", e);
        }
    }

    @Override
    public RateLimitResult tryAcquire(String key, int limit, int windowSeconds) throws Exception {
        // Execute script with KEYS[1] = key, ARGV = limit, window, now
        long now = Instant.now().getEpochSecond();
        List<Object> res = redisTemplate.execute(redisScript, Collections.singletonList(key),
                String.valueOf(limit), String.valueOf(windowSeconds), String.valueOf(now));
        if (res == null || res.isEmpty()) {
            throw new IllegalStateException("Unexpected empty result from rate limiter script");
        }
        // Lua returns {allowedFlag, current, ttl}
        // allowedFlag may be 1 or 0 (number or string)
        int allowedFlag = Integer.parseInt(String.valueOf(res.get(0)));
        int current = Integer.parseInt(String.valueOf(res.get(1)));
        int ttl = Integer.parseInt(String.valueOf(res.get(2)));
        return new RateLimitResult(allowedFlag == 1, current, ttl);
    }
}

