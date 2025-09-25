package com.quickbite.metrics;

import com.quickbite.ratelimit.RateLimiterService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.annotation.Configuration;

/**
 * Simple AOP wrapper to instrument RateLimiterService.allow calls.
 */
@Aspect
@Configuration
public class RateLimitMetricsAspect {

    private final Counter allowedCounter;
    private final Counter blockedCounter;

    public RateLimitMetricsAspect(MeterRegistry registry) {
        this.allowedCounter = Counter.builder("ratelimit.decisions")
            .tag("outcome", "allowed")
            .description("Number of allowed requests by rate limiter")
            .register(registry);
        this.blockedCounter = Counter.builder("ratelimit.decisions")
            .tag("outcome", "blocked")
            .description("Number of blocked requests by rate limiter")
            .register(registry);
    }

    @Around("execution(* com.quickbite.ratelimit.RateLimiterService.allow(..))")
    public Object aroundAllow(ProceedingJoinPoint pjp) throws Throwable {
        Object result = pjp.proceed();
        if (result instanceof Boolean b) {
            if (b) allowedCounter.increment(); else blockedCounter.increment();
        }
        return result;
    }
}