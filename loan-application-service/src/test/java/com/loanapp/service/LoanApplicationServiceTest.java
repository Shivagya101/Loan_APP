package com.loanapp.service;

import com.loanapp.client.UserClientResponse;
import com.loanapp.client.UserServiceClient;
import com.loanapp.dto.ApplyLoanRequest;
import com.loanapp.dto.LoanResponse;
import com.loanapp.dto.ReviewLoanRequest;
import com.loanapp.entity.LoanApplication;
import com.loanapp.entity.LoanStatus;
import com.loanapp.exception.InvalidLoanStateException;
import com.loanapp.exception.LoanNotFoundException;
import com.loanapp.exception.UserNotFoundException;
import com.loanapp.repository.LoanApplicationRepository;
import com.loanapp.service.LoanApprovalService.ApprovalDecision;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoanApplicationServiceTest {

    @Mock
    private LoanApplicationRepository loanApplicationRepository;

    @Mock
    private LoanApprovalService loanApprovalService;

    @Mock
    private UserServiceClient userServiceClient;

    @InjectMocks
    private LoanApplicationService loanApplicationService;

    private UserClientResponse sampleUser(Long userId) {
        return new UserClientResponse(
                userId,
                "Aarav Sharma",
                "aarav@example.com",
                new BigDecimal("100000.00"),
                790,
                LocalDateTime.now()
        );
    }

    @Test
    @DisplayName("applyForLoan: fetches user via Feign, evaluates eligibility, trims purpose, and saves loan")
    void applyForLoan_evaluatesAndSavesLoan_whenUserExists() {
        UserClientResponse remoteUser = sampleUser(10L);
        ApplyLoanRequest applyLoanRequest = new ApplyLoanRequest(
                10L, new BigDecimal("200000.00"), 12, "  Home Renovation  ");

        when(userServiceClient.getUserById(10L)).thenReturn(remoteUser);
        when(loanApplicationRepository.sumApprovedAmountByUserId(10L)).thenReturn(BigDecimal.ZERO);
        when(loanApprovalService.evaluateLoanEligibility(
                remoteUser, new BigDecimal("200000.00"), 12, BigDecimal.ZERO))
                .thenReturn(new ApprovalDecision(LoanStatus.APPROVED, "Auto-approved"));
        when(loanApplicationRepository.save(any(LoanApplication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoanResponse response = loanApplicationService.applyForLoan(applyLoanRequest);

        ArgumentCaptor<LoanApplication> loanCaptor = ArgumentCaptor.forClass(LoanApplication.class);
        verify(loanApplicationRepository).save(loanCaptor.capture());

        assertThat(loanCaptor.getValue().getPurpose()).isEqualTo("Home Renovation");
        assertThat(response.userId()).isEqualTo(10L);
        assertThat(response.status()).isEqualTo(LoanStatus.APPROVED);
        assertThat(response.decisionReason()).isEqualTo("Auto-approved");
    }

    @Test
    @DisplayName("applyForLoan: throws UserNotFoundException and does not save when remote user is missing")
    void applyForLoan_throwsUserNotFoundException_whenRemoteUserMissing() {
        ApplyLoanRequest applyLoanRequest = new ApplyLoanRequest(
                999L, new BigDecimal("50000.00"), 12, "Travel");

        when(userServiceClient.getUserById(999L))
                .thenThrow(new UserNotFoundException("No user exists with id: 999"));

        assertThatThrownBy(() -> loanApplicationService.applyForLoan(applyLoanRequest))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("999");

        verify(loanApplicationRepository, never()).save(any());
    }

    @Test
    @DisplayName("getLoanById: returns LoanResponse when loan exists")
    void getLoanById_returnsLoanResponse_whenFound() {
        LoanApplication existingLoan = new LoanApplication(
                10L, new BigDecimal("200000.00"), 12, "Home Renovation", LoanStatus.APPROVED, "Auto-approved");
        when(loanApplicationRepository.findById(1L)).thenReturn(Optional.of(existingLoan));

        LoanResponse response = loanApplicationService.getLoanById(1L);

        assertThat(response.userId()).isEqualTo(10L);
        assertThat(response.requestedAmount()).isEqualByComparingTo("200000.00");
        assertThat(response.tenureMonths()).isEqualTo(12);
        assertThat(response.purpose()).isEqualTo("Home Renovation");
        assertThat(response.status()).isEqualTo(LoanStatus.APPROVED);
    }

    @Test
    @DisplayName("getLoanById: throws LoanNotFoundException when loan id does not exist")
    void getLoanById_throwsLoanNotFoundException_whenMissing() {
        when(loanApplicationRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> loanApplicationService.getLoanById(404L))
                .isInstanceOf(LoanNotFoundException.class)
                .hasMessageContaining("404");
    }

    @Test
    @DisplayName("getLoansByUserId: validates remote user and returns mapped loan list")
    void getLoansByUserId_returnsLoanList_whenUserExists() {
        LoanApplication firstLoan = new LoanApplication(
                10L, new BigDecimal("50000.00"), 12, "Gadget", LoanStatus.APPROVED, "Auto-approved");
        LoanApplication secondLoan = new LoanApplication(
                10L, new BigDecimal("150000.00"), 24, "Education", LoanStatus.PENDING_REVIEW, "Manual review");

        when(userServiceClient.getUserById(10L)).thenReturn(sampleUser(10L));
        when(loanApplicationRepository.findByUserId(10L)).thenReturn(List.of(firstLoan, secondLoan));

        List<LoanResponse> loans = loanApplicationService.getLoansByUserId(10L);

        assertThat(loans).hasSize(2);
        assertThat(loans).extracting(LoanResponse::purpose).containsExactly("Gadget", "Education");
    }

    @Test
    @DisplayName("getLoansByUserId: throws UserNotFoundException and skips DB query when remote user is missing")
    void getLoansByUserId_throwsUserNotFoundException_whenRemoteUserMissing() {
        when(userServiceClient.getUserById(999L))
                .thenThrow(new UserNotFoundException("No user exists with id: 999"));

        assertThatThrownBy(() -> loanApplicationService.getLoansByUserId(999L))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("999");

        verify(loanApplicationRepository, never()).findByUserId(any());
    }

    @Test
    @DisplayName("reviewLoan: updates status and trimmed reason for a PENDING_REVIEW loan")
    void reviewLoan_updatesStatusAndReason_whenPendingReview() {
        LoanApplication pendingLoan = new LoanApplication(
                10L, new BigDecimal("120000.00"), 12, "Medical", LoanStatus.PENDING_REVIEW, "Manual review");
        ReviewLoanRequest reviewLoanRequest = new ReviewLoanRequest(false, "  High credit utilization  ");

        when(loanApplicationRepository.findById(5L)).thenReturn(Optional.of(pendingLoan));
        when(loanApplicationRepository.save(any(LoanApplication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoanResponse reviewed = loanApplicationService.reviewLoan(5L, reviewLoanRequest);

        assertThat(reviewed.status()).isEqualTo(LoanStatus.REJECTED);
        assertThat(reviewed.decisionReason()).isEqualTo("High credit utilization");
    }

    @Test
    @DisplayName("reviewLoan: throws LoanNotFoundException when loan id does not exist")
    void reviewLoan_throwsLoanNotFoundException_whenMissing() {
        ReviewLoanRequest reviewLoanRequest = new ReviewLoanRequest(true, "Verified documents");
        when(loanApplicationRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> loanApplicationService.reviewLoan(404L, reviewLoanRequest))
                .isInstanceOf(LoanNotFoundException.class)
                .hasMessageContaining("404");

        verify(loanApplicationRepository, never()).save(any());
    }

    @Test
    @DisplayName("reviewLoan: throws InvalidLoanStateException when loan is already finalized")
    void reviewLoan_throwsInvalidLoanStateException_whenAlreadyFinalized() {
        LoanApplication approvedLoan = new LoanApplication(
                10L, new BigDecimal("180000.00"), 12, "Education", LoanStatus.APPROVED, "Auto-approved");
        ReviewLoanRequest reviewLoanRequest = new ReviewLoanRequest(false, "Late rejection attempt");

        when(loanApplicationRepository.findById(7L)).thenReturn(Optional.of(approvedLoan));

        assertThatThrownBy(() -> loanApplicationService.reviewLoan(7L, reviewLoanRequest))
                .isInstanceOf(InvalidLoanStateException.class)
                .hasMessageContaining("APPROVED");

        verify(loanApplicationRepository, never()).save(any());
    }
}
