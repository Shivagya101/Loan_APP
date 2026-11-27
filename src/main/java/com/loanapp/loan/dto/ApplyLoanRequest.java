package com.loanapp.loan.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ApplyLoanRequest(
        @NotNull(message = "User ID is required")
        @Positive(message = "User ID must be positive")
        Long userId,

        @NotNull(message = "Requested amount is required")
        @DecimalMin(value = "1000.00", message = "Requested amount must be at least 1,000")
        @DecimalMax(value = "10000000.00", message = "Requested amount cannot exceed 10,000,000")
        BigDecimal requestedAmount,

        @NotNull(message = "Tenure in months is required")
        @Min(value = 3, message = "Tenure must be at least 3 months")
        @Max(value = 360, message = "Tenure cannot exceed 360 months")
        Integer tenureMonths,

        @NotBlank(message = "Purpose must not be blank")
        @Size(max = 200, message = "Purpose cannot exceed 200 characters")
        String purpose
) {
}
