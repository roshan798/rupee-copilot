package com.roshan798.rupee_copilot.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
public class PerformanceLoggingAspect {

    // Intercepts all public methods inside your service package
    @Around("execution(* com.roshan798.rupee_copilot.service..*(..))")
    public Object logSlowServiceCalls(ProceedingJoinPoint joinPoint) throws Throwable {
        long startNs = System.nanoTime();
        try {
            return joinPoint.proceed();
        } finally {
            long durationMs = (System.nanoTime() - startNs) / 1_000_000;
            if (durationMs > 200) {
                log.warn("Slow service call: {}.{}() took {} ms",
                        joinPoint.getSignature().getDeclaringType().getSimpleName(),
                        joinPoint.getSignature().getName(),
                        durationMs);
            }
        }
    }
}