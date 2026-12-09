package com.loanapp.repository;

import com.loanapp.entity.LoanApplication;
import com.loanapp.entity.LoanStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class LoanApplicationRepositoryTest {

    @Autowired
    private LoanApplicationRepository loanApplicationRepository;

    @Test
    @DisplayName("sumApprovedAmountByUserId sums only APPROVED loans belonging to the given user")
    void sumApprovedAmountByUserId_returnsSumOfOnlyApprovedLoansForGivenUser() {
        loanApplicationRepository.save(new LoanApplication(
                10L, new BigDecimal("100000.00"), 12, "Car", LoanStatus.APPROVED, "Auto-approved"));
        loanApplicationRepository.save(new LoanApplication(
                10L, new BigDecimal("250000.00"), 24, "Home", LoanStatus.APPROVED, "Auto-approved"));
        loanApplicationRepository.save(new LoanApplication(
                10L, new BigDecimal("50000.00"), 12, "Bike", LoanStatus.REJECTED, "Low credit score"));
        loanApplicationRepository.save(new LoanApplication(
                10L, new BigDecimal("75000.00"), 12, "Education", LoanStatus.PENDING_REVIEW, "Manual review"));
        loanApplicationRepository.save(new LoanApplication(
                20L, new BigDecimal("90000.00"), 12, "Other User Loan", LoanStatus.APPROVED, "Auto-approved"));

        BigDecimal totalApproved = loanApplicationRepository.sumApprovedAmountByUserId(10L);

        assertThat(totalApproved).isEqualByComparingTo("350000.00");
    }

    @Test
    @DisplayName("sumApprovedAmountByUserId returns 0 when user has no approved loans")
    void sumApprovedAmountByUserId_returnsZero_whenUserHasNoApprovedLoans() {
        loanApplicationRepository.save(new LoanApplication(
                30L, new BigDecimal("80000.00"), 12, "Travel", LoanStatus.PENDING_REVIEW, "Manual review"));

        BigDecimal totalApproved = loanApplicationRepository.sumApprovedAmountByUserId(30L);

        assertThat(totalApproved).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("findByStatusAndMinAmount returns paginated loans matching status and >= minAmount")
    void findByStatusAndMinAmount_returnsOnlyMatchingPaginatedLoans() {
        loanApplicationRepository.save(new LoanApplication(
                40L, new BigDecimal("50000.00"), 12, "Gadget", LoanStatus.APPROVED, "Auto-approved"));
        loanApplicationRepository.save(new LoanApplication(
                40L, new BigDecimal("100000.00"), 12, "Education", LoanStatus.APPROVED, "Auto-approved"));
        loanApplicationRepository.save(new LoanApplication(
                40L, new BigDecimal("300000.00"), 24, "Car", LoanStatus.APPROVED, "Auto-approved"));
        loanApplicationRepository.save(new LoanApplication(
                40L, new BigDecimal("400000.00"), 36, "Business", LoanStatus.REJECTED, "Rejected"));

        Page<LoanApplication> result = loanApplicationRepository.findByStatusAndMinAmount(
                LoanStatus.APPROVED,
                new BigDecimal("100000.00"),
                PageRequest.of(0, 5)
        );

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent())
                .extracting(LoanApplication::getPurpose)
                .containsExactlyInAnyOrder("Education", "Car");
    }
}
