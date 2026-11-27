package com.loanapp.loan.service;

import com.loanapp.loan.dto.ApplyLoanRequest;
import com.loanapp.loan.dto.LoanDecisionRequest;
import com.loanapp.loan.dto.LoanResponse;
import com.loanapp.loan.entity.LoanApplication;
import com.loanapp.loan.entity.LoanStatus;
import com.loanapp.loan.exception.InvalidLoanStateException;
import com.loanapp.loan.exception.LoanNotFoundException;
import com.loanapp.loan.repository.LoanApplicationRepository;
import com.loanapp.loan.service.LoanApprovalService.ApprovalDecision;
import com.loanapp.user.dto.UserResponse;
import com.loanapp.user.service.UserService;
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
    private final UserService userService;

    public LoanApplicationService(
            LoanApplicationRepository loanApplicationRepository,
            LoanApprovalService loanApprovalService,
            UserService userService) {
        this.loanApplicationRepository = loanApplicationRepository;
        this.loanApprovalService = loanApprovalService;
        this.userService = userService;
    }

    @Transactional
    public LoanResponse applyForLoan(ApplyLoanRequest request) {
        // Cross-module call through UserService boundary (will become an OpenFeign REST call in Phase 3)
        UserResponse user = userService.getUserById(request.userId());

        BigDecimal existingApproved = loanApplicationRepository.sumApprovedAmountByUserId(user.id());
        ApprovalDecision decision = loanApprovalService.evaluate(
                user,
                request.requestedAmount(),
                request.tenureMonths(),
                existingApproved
        );

        LoanApplication application = new LoanApplication(
                user.id(),
                request.requestedAmount(),
                request.tenureMonths(),
                request.purpose().trim(),
                decision.status(),
                decision.reason()
        );

        LoanApplication saved = loanApplicationRepository.save(application);
        return LoanResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public LoanResponse getLoanById(Long id) {
        LoanApplication loan = loanApplicationRepository.findById(id)
                .orElseThrow(() -> new LoanNotFoundException(id));
        return LoanResponse.from(loan);
    }

    @Transactional(readOnly = true)
    public Page<LoanResponse> getLoans(LoanStatus status, BigDecimal minAmount, Pageable pageable) {
        Page<LoanApplication> page;
        if (status != null && minAmount != null) {
            page = loanApplicationRepository.findByStatusAndMinAmount(status, minAmount, pageable);
        } else if (status != null) {
            page = loanApplicationRepository.findByStatus(status, pageable);
        } else {
            page = loanApplicationRepository.findAll(pageable);
        }
        return page.map(LoanResponse::from);
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> getLoansByUserId(Long userId) {
        userService.getUserById(userId);
        return loanApplicationRepository.findByUserId(userId)
                .stream()
                .map(LoanResponse::from)
                .toList();
    }

    @Transactional
    public LoanResponse reviewLoan(Long id, LoanDecisionRequest request) {
        LoanApplication loan = loanApplicationRepository.findById(id)
                .orElseThrow(() -> new LoanNotFoundException(id));

        if (loan.getStatus() != LoanStatus.PENDING_REVIEW) {
            throw new InvalidLoanStateException(id, loan.getStatus());
        }

        loan.setStatus(request.approved() ? LoanStatus.APPROVED : LoanStatus.REJECTED);
        loan.setDecisionReason(request.reason().trim());

        LoanApplication updated = loanApplicationRepository.save(loan);
        return LoanResponse.from(updated);
    }
}
