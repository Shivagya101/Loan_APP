package com.loanapp.dto;

import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.Map;

public record ApiErrorResponse(
        LocalDateTime timestamp,
        int status,
        String errorType,
        String errorMessage,
        Map<String, String> fieldErrors
) {
    public static ApiErrorResponse createError(HttpStatus httpStatus, String errorMessage) {
        return new ApiErrorResponse(
                LocalDateTime.now(),
                httpStatus.value(),
                httpStatus.getReasonPhrase(),
                errorMessage,
                Map.of()
        );
    }

    public static ApiErrorResponse createValidationError(
            HttpStatus httpStatus,
            String errorMessage,
            Map<String, String> fieldErrors) {
        return new ApiErrorResponse(
                LocalDateTime.now(),
                httpStatus.value(),
                httpStatus.getReasonPhrase(),
                errorMessage,
                fieldErrors
        );
    }
}
