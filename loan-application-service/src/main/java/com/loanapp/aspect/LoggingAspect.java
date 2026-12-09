package com.loanapp.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    @Around("execution(* com.loanapp.controller..*(..))")
    public Object logControllerRequestAndResponse(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().toShortString();
        String methodArguments = Arrays.toString(joinPoint.getArgs());
        long startNanos = System.nanoTime();

        log.info("[REQ] {} args={}", methodName, methodArguments);

        Object result = joinPoint.proceed();
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
        log.info("[RES] {} completed in {} ms -> {}", methodName, elapsedMs, result);
        return result;
    }

    @Around("execution(* com.loanapp.service..*(..))")
    public Object logServiceExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().toShortString();
        long startNanos = System.nanoTime();

        try {
            Object result = joinPoint.proceed();
            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
            log.info("[AOP] {} completed in {} ms", methodName, elapsedMs);
            return result;
        } catch (Throwable exception) {
            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
            log.warn("[AOP] {} failed after {} ms: {}", methodName, elapsedMs, exception.getMessage());
            throw exception;
        }
    }
}
