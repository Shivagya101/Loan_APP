package com.loanapp.service;

import com.loanapp.client.UserClientResponse;
import com.loanapp.entity.LoanStatus;
import com.loanapp.service.LoanApprovalService.ApprovalDecision;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class LoanApprovalServiceTest {

    private LoanApprovalService loanApprovalService;

    @BeforeEach
    void setUp() {
        loanApprovalService = new LoanApprovalService();
    }

    private UserClientResponse userWith(String monthlyIncome, int creditScore) {
        return new UserClientResponse(
                1L,
                "Test User",
                "user@example.com",
                new BigDecimal(monthlyIncome),
                creditScore,
                LocalDateTime.now()
        );
    }

    @Test
    @DisplayName("evaluateLoanEligibility: auto-approves when credit score >= 750, EMI <= 40% income, and exposure <= 24x income")
    void evaluateLoanEligibility_autoApproves_whenStrongProfile() {
        UserClientResponse user = userWith("100000.00", 750);

        // Monthly EMI = 240000 / 12 = 20000 <= 40000 (40% of 100000); exposure = 240000 <= 2400000
        ApprovalDecision decision = loanApprovalService.evaluateLoanEligibility(
                user,
                new BigDecimal("240000.00"),
                12,
                BigDecimal.ZERO
        );

        assertThat(decision.status()).isEqualTo(LoanStatus.APPROVED);
        assertThat(decision.reason()).contains("Auto-approved");
    }

    @Test
    @DisplayName("evaluateLoanEligibility: returns PENDING_REVIEW when credit score is between 650 and 749 and EMI/exposure are valid")
    void evaluateLoanEligibility_returnsPendingReview_whenMidCreditScore() {
        UserClientResponse minMidUser = userWith("80000.00", 650);
        UserClientResponse maxMidUser = userWith("80000.00", 749);

        ApprovalDecision minDecision = loanApprovalService.evaluateLoanEligibility(
                minMidUser, new BigDecimal("120000.00"), 12, BigDecimal.ZERO);
        ApprovalDecision maxDecision = loanApprovalService.evaluateLoanEligibility(
                maxMidUser, new BigDecimal("120000.00"), 12, BigDecimal.ZERO);

        assertThat(minDecision.status()).isEqualTo(LoanStatus.PENDING_REVIEW);
        assertThat(minDecision.reason()).contains("manual review");

        assertThat(maxDecision.status()).isEqualTo(LoanStatus.PENDING_REVIEW);
        assertThat(maxDecision.reason()).contains("manual review");
    }

    @Test
    @DisplayName("evaluateLoanEligibility: rejects when credit score is below 650")
    void evaluateLoanEligibility_rejects_whenCreditScoreBelowMinimum() {
        UserClientResponse lowScoreUser = userWith("150000.00", 649);

        ApprovalDecision decision = loanApprovalService.evaluateLoanEligibility(
                lowScoreUser,
                new BigDecimal("50000.00"),
                12,
                BigDecimal.ZERO
        );

        assertThat(decision.status()).isEqualTo(LoanStatus.REJECTED);
        assertThat(decision.reason()).contains("649").contains("650");
    }

    @Test
    @DisplayName("evaluateLoanEligibility: rejects when estimated monthly installment exceeds 40% of monthly income")
    void evaluateLoanEligibility_rejects_whenEmiExceeds40PercentOfIncome() {
        UserClientResponse user = userWith("50000.00", 800);

        // Max affordable EMI = 40% of 50000 = 20000.00; 240012 / 12 = 20001.00 > 20000.00
        ApprovalDecision decision = loanApprovalService.evaluateLoanEligibility(
                user,
                new BigDecimal("240012.00"),
                12,
                BigDecimal.ZERO
        );

        assertThat(decision.status()).isEqualTo(LoanStatus.REJECTED);
        assertThat(decision.reason()).contains("exceeds 40% of monthly income");
    }

    @Test
    @DisplayName("evaluateLoanEligibility: allows loan when estimated monthly installment is exactly 40% of monthly income")
    void evaluateLoanEligibility_allows_whenEmiIsExactly40PercentOfIncome() {
        UserClientResponse user = userWith("50000.00", 780);

        // 240000 / 12 = 20000.00 == 40% of 50000
        ApprovalDecision decision = loanApprovalService.evaluateLoanEligibility(
                user,
                new BigDecimal("240000.00"),
                12,
                BigDecimal.ZERO
        );

        assertThat(decision.status()).isEqualTo(LoanStatus.APPROVED);
        assertThat(decision.reason()).contains("Auto-approved");
    }

    @Test
    @DisplayName("evaluateLoanEligibility: rejects when existing approved loans + new request exceed 24x monthly income")
    void evaluateLoanEligibility_rejects_whenTotalExposureExceedsLimit() {
        UserClientResponse user = userWith("50000.00", 820);

        // Max exposure = 24 * 50000 = 1,200,000; existing = 1,100,000 + requested = 150,000 = 1,250,000 > 1,200,000
        // Monthly EMI of new loan = 150000 / 12 = 12500 <= 20000 (affordable EMI, but fails total exposure!)
        ApprovalDecision decision = loanApprovalService.evaluateLoanEligibility(
                user,
                new BigDecimal("150000.00"),
                12,
                new BigDecimal("1100000.00")
        );

        assertThat(decision.status()).isEqualTo(LoanStatus.REJECTED);
        assertThat(decision.reason()).contains("Total loan exposure").contains("1200000");
    }
}
