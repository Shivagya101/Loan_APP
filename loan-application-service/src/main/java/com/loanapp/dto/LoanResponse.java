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
    public static LoanResponse from(LoanApplication loan) {
        return new LoanResponse(
                loan.getId(),
                loan.getUserId(),
                loan.getRequestedAmount(),
                loan.getTenureMonths(),
                loan.getPurpose(),
                loan.getStatus(),
                loan.getDecisionReason(),
                loan.getCreatedAt()
        );
    }
}
