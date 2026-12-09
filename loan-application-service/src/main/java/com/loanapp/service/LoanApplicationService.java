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
import com.loanapp.repository.LoanApplicationRepository;
import com.loanapp.service.LoanApprovalService.ApprovalDecision;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class LoanApplicationService {

    private final LoanApplicationRepository loanApplicationRepository;
    private final LoanApprovalService loanApprovalService;
    private final UserServiceClient userServiceClient;

    public LoanApplicationService(
            LoanApplicationRepository loanApplicationRepository,
            LoanApprovalService loanApprovalService,
            UserServiceClient userServiceClient) {
        this.loanApplicationRepository = loanApplicationRepository;
        this.loanApprovalService = loanApprovalService;
        this.userServiceClient = userServiceClient;
    }

    @Transactional
    public LoanResponse applyForLoan(ApplyLoanRequest applyLoanRequest) {
        // Remote REST call to user-service via OpenFeign
        UserClientResponse user = userServiceClient.getUserById(applyLoanRequest.userId());

        BigDecimal existingApprovedAmount = loanApplicationRepository.sumApprovedAmountByUserId(user.id());
        ApprovalDecision approvalDecision = loanApprovalService.evaluateLoanEligibility(
                user,
                applyLoanRequest.requestedAmount(),
                applyLoanRequest.tenureMonths(),
                existingApprovedAmount
        );

        LoanApplication loanApplication = new LoanApplication(
                user.id(),
                applyLoanRequest.requestedAmount(),
                applyLoanRequest.tenureMonths(),
                applyLoanRequest.purpose().trim(),
                approvalDecision.status(),
                approvalDecision.reason()
        );

        LoanApplication savedLoan = loanApplicationRepository.save(loanApplication);
        return LoanResponse.fromEntity(savedLoan);
    }

    @Transactional(readOnly = true)
    public LoanResponse getLoanById(Long loanId) {
        LoanApplication existingLoan = loanApplicationRepository.findById(loanId)
                .orElseThrow(() -> new LoanNotFoundException(loanId));
        return LoanResponse.fromEntity(existingLoan);
    }

    @Transactional(readOnly = true)
    public Page<LoanResponse> getLoans(LoanStatus status, BigDecimal minAmount, Pageable pageable) {
        Page<LoanApplication> loanPage;
        if (status != null && minAmount != null) {
            loanPage = loanApplicationRepository.findByStatusAndMinAmount(status, minAmount, pageable);
        } else if (status != null) {
            loanPage = loanApplicationRepository.findByStatus(status, pageable);
        } else {
            loanPage = loanApplicationRepository.findAll(pageable);
        }
        return loanPage.map(LoanResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> getLoansByUserId(Long userId) {
        // Validates the user exists in user-service before listing loans
        userServiceClient.getUserById(userId);
        return loanApplicationRepository.findByUserId(userId)
                .stream()
                .map(LoanResponse::fromEntity)
                .toList();
    }

    @Transactional
    public LoanResponse reviewLoan(Long loanId, ReviewLoanRequest reviewLoanRequest) {
        LoanApplication existingLoan = loanApplicationRepository.findById(loanId)
                .orElseThrow(() -> new LoanNotFoundException(loanId));

        if (existingLoan.getStatus() != LoanStatus.PENDING_REVIEW) {
            throw new InvalidLoanStateException(loanId, existingLoan.getStatus());
        }

        existingLoan.setStatus(reviewLoanRequest.approved() ? LoanStatus.APPROVED : LoanStatus.REJECTED);
        existingLoan.setDecisionReason(reviewLoanRequest.reason().trim());

        LoanApplication updatedLoan = loanApplicationRepository.save(existingLoan);
        return LoanResponse.fromEntity(updatedLoan);
    }
}
