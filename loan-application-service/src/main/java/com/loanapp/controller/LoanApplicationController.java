package com.loanapp.controller;

import com.loanapp.dto.ApplyLoanRequest;
import com.loanapp.dto.LoanResponse;
import com.loanapp.dto.ReviewLoanRequest;
import com.loanapp.entity.LoanStatus;
import com.loanapp.service.LoanApplicationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/loans")
public class LoanApplicationController {

    private final LoanApplicationService loanApplicationService;

    public LoanApplicationController(LoanApplicationService loanApplicationService) {
        this.loanApplicationService = loanApplicationService;
    }

    @PostMapping
    public ResponseEntity<LoanResponse> applyForLoan(@Valid @RequestBody ApplyLoanRequest applyLoanRequest) {
        LoanResponse createdLoan = loanApplicationService.applyForLoan(applyLoanRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdLoan);
    }

    @GetMapping("/{loanId}")
    public LoanResponse getLoanById(@PathVariable Long loanId) {
        return loanApplicationService.getLoanById(loanId);
    }

    @GetMapping
    public Page<LoanResponse> getLoans(
            @RequestParam(required = false) LoanStatus status,
            @RequestParam(required = false) BigDecimal minAmount,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return loanApplicationService.getLoans(status, minAmount, pageable);
    }

    @GetMapping("/user/{userId}")
    public List<LoanResponse> getLoansByUserId(@PathVariable Long userId) {
        return loanApplicationService.getLoansByUserId(userId);
    }

    @PatchMapping("/{loanId}/decision")
    public LoanResponse reviewLoan(
            @PathVariable Long loanId,
            @Valid @RequestBody ReviewLoanRequest reviewLoanRequest) {
        return loanApplicationService.reviewLoan(loanId, reviewLoanRequest);
    }
}
