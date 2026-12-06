package com.loanapp.dto;

import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.Map;

public record ApiErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        Map<String, String> fieldErrors
) {
    public static ApiErrorResponse createError(HttpStatus httpStatus, String message) {
        return new ApiErrorResponse(
                LocalDateTime.now(),
                httpStatus.value(),
                httpStatus.getReasonPhrase(),
                message,
                Map.of()
        );
    }

    public static ApiErrorResponse createValidationError(
            HttpStatus httpStatus,
            String message,
            Map<String, String> fieldErrors) {
        return new ApiErrorResponse(
                LocalDateTime.now(),
                httpStatus.value(),
                httpStatus.getReasonPhrase(),
                message,
                fieldErrors
        );
    }
}
