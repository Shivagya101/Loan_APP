package com.loanapp.dto;

import com.loanapp.entity.LoanApplication;
import com.loanapp.entity.LoanStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LoanResponse(
        Long id,
        Long userId,
        BigDecimal requestedAmount,
        Integer tenureMonths,
        String purpose,
        LoanStatus status,
        String decisionReason,
        LocalDateTime createdAt
) {
    public static LoanResponse fromEntity(LoanApplication loanApplication) {
        return new LoanResponse(
                loanApplication.getId(),
                loanApplication.getUserId(),
                loanApplication.getRequestedAmount(),
                loanApplication.getTenureMonths(),
                loanApplication.getPurpose(),
                loanApplication.getStatus(),
                loanApplication.getDecisionReason(),
                loanApplication.getCreatedAt()
        );
    }
}
