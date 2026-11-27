package com.loanapp.loan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LoanDecisionRequest(
        @NotNull(message = "Approval decision (true/false) is required")
        Boolean approved,

        @NotBlank(message = "Decision reason must not be blank")
        @Size(max = 255, message = "Decision reason cannot exceed 255 characters")
        String reason
) {
}
