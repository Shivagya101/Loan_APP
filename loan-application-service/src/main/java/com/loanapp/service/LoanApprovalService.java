package com.loanapp.service;

import com.loanapp.client.UserClientResponse;
import com.loanapp.entity.LoanStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Domain Service encapsulating pure loan eligibility and affordability rules.
 * Keeps business decision logic decoupled from database persistence and HTTP transport.
 */
@Service
public class LoanApprovalService {

    private static final int MIN_CREDIT_SCORE = 650;
    private static final int AUTO_APPROVE_CREDIT_SCORE = 750;
    private static final BigDecimal MAX_EMI_INCOME_RATIO = new BigDecimal("0.40");
    private static final BigDecimal MAX_EXPOSURE_INCOME_MULTIPLIER = new BigDecimal("24");

    public record ApprovalDecision(LoanStatus status, String reason) {
    }

    public ApprovalDecision evaluateLoanEligibility(
            UserClientResponse user,
            BigDecimal requestedAmount,
            int tenureMonths,
            BigDecimal existingApprovedAmount) {

        if (user.creditScore() < MIN_CREDIT_SCORE) {
            return new ApprovalDecision(
                    LoanStatus.REJECTED,
                    "Credit score (" + user.creditScore() + ") is below the minimum threshold of " + MIN_CREDIT_SCORE
            );
        }

        BigDecimal estimatedMonthlyEmi = requestedAmount.divide(
                BigDecimal.valueOf(tenureMonths), 2, RoundingMode.HALF_UP);
        BigDecimal maxAffordableEmi = user.monthlyIncome()
                .multiply(MAX_EMI_INCOME_RATIO)
                .setScale(2, RoundingMode.HALF_UP);

        if (estimatedMonthlyEmi.compareTo(maxAffordableEmi) > 0) {
            return new ApprovalDecision(
                    LoanStatus.REJECTED,
                    "Estimated monthly installment (" + estimatedMonthlyEmi
                            + ") exceeds 40% of monthly income (" + maxAffordableEmi + ")"
            );
        }

        BigDecimal projectedExposure = existingApprovedAmount.add(requestedAmount);
        BigDecimal maxAllowedExposure = user.monthlyIncome().multiply(MAX_EXPOSURE_INCOME_MULTIPLIER);

        if (projectedExposure.compareTo(maxAllowedExposure) > 0) {
            return new ApprovalDecision(
                    LoanStatus.REJECTED,
                    "Total loan exposure (" + projectedExposure
                            + ") exceeds maximum allowed limit (" + maxAllowedExposure + ")"
            );
        }

        if (user.creditScore() >= AUTO_APPROVE_CREDIT_SCORE) {
            return new ApprovalDecision(
                    LoanStatus.APPROVED,
                    "Auto-approved based on strong credit score and affordable installment"
            );
        }

        return new ApprovalDecision(
                LoanStatus.PENDING_REVIEW,
                "Eligible for manual review (credit score between 650 and 749)"
        );
    }
}
