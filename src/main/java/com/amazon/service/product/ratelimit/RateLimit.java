package com.amazon.service.product.ratelimit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {
    int limit();
    int periodSeconds();
    String key() default ""; // SpEL expression, e.g. #id or #p0
    boolean fallbackOnError() default true;
}

