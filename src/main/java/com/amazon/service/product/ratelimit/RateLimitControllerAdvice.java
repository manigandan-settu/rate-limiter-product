package com.amazon.service.product.ratelimit;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class RateLimitControllerAdvice {

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<String> handle(RateLimitExceededException ex) {
        HttpHeaders headers = new HttpHeaders();
        headers.add("Retry-After", String.valueOf(ex.getRetryAfterSeconds()));
        return new ResponseEntity<>("Rate limit exceeded", headers, HttpStatus.TOO_MANY_REQUESTS);
    }
}

