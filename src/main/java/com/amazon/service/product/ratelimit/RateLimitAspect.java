package com.amazon.service.product.ratelimit;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.lang.reflect.Method;

@Aspect
@Component
@Order(1)
public class RateLimitAspect {

    private final RateLimiterService redisLimiter;
    private final RateLimiterService inMemoryLimiter;

    private final ExpressionParser parser = new SpelExpressionParser();

    public RateLimitAspect(RedisRateLimiterService redisLimiter, InMemoryRateLimiterService inMemoryLimiter) {
        this.redisLimiter = redisLimiter;
        this.inMemoryLimiter = inMemoryLimiter;
    }

    @Around("@annotation(com.amazon.service.product.ratelimit.RateLimit)")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        MethodSignature ms = (MethodSignature) pjp.getSignature();
        Method method = ms.getMethod();
        RateLimit rl = method.getAnnotation(RateLimit.class);
        if (rl == null) {
            // check on class
            rl = pjp.getTarget().getClass().getAnnotation(RateLimit.class);
        }
        int limit = rl.limit();
        int window = rl.periodSeconds();
        String keyExpr = rl.key();

        String key = buildKey(pjp, method, keyExpr);

        try {
            RateLimitResult res = redisLimiter.tryAcquire(key, limit, window);
            if (!res.allowed()) {
                throw new RateLimitExceededException("Rate limit exceeded", res.ttlSeconds());
            }
        } catch (Exception ex) {
            if (rl.fallbackOnError()) {
                // attempt in-memory fallback
                RateLimitResult res = inMemoryLimiter.tryAcquire(key, limit, window);
                if (!res.allowed()) {
                    throw new RateLimitExceededException("Rate limit exceeded (in-memory)", res.ttlSeconds());
                }
            } else {
                // fail-open: allow the request if fallback disabled
            }
        }

        return pjp.proceed();
    }

    private String buildKey(ProceedingJoinPoint pjp, Method method, String keyExpr) {
        StringBuilder sb = new StringBuilder();
        sb.append("rate:").append(method.getDeclaringClass().getSimpleName()).append(":").append(method.getName());
        if (keyExpr != null && !keyExpr.isBlank()) {
            try {
                Expression expr = parser.parseExpression(keyExpr);
                StandardEvaluationContext ctx = new StandardEvaluationContext();
                Object[] args = pjp.getArgs();
                for (int i = 0; i < args.length; i++) {
                    ctx.setVariable("p" + i, args[i]);
                }
                // also expose arg names p0..pN and method param names are not present without debug info
                Object val = expr.getValue(ctx);
                sb.append(":").append(String.valueOf(val));
            } catch (Exception e) {
                sb.append(":unknown");
            }
        }

        // Optionally include remote IP if available
        try {
            RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                Object ip = attrs.getAttribute("remoteAddr", RequestAttributes.SCOPE_REQUEST);
                if (ip != null) {
                    sb.append(":").append(String.valueOf(ip));
                }
            }
        } catch (Exception ignored) {
        }

        return sb.toString();
    }
}

