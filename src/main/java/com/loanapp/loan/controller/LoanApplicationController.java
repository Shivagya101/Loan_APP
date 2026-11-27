package com.loanapp.loan.controller;

import com.loanapp.loan.dto.ApplyLoanRequest;
import com.loanapp.loan.dto.LoanDecisionRequest;
import com.loanapp.loan.dto.LoanResponse;
import com.loanapp.loan.entity.LoanStatus;
import com.loanapp.loan.service.LoanApplicationService;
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
    public ResponseEntity<LoanResponse> applyForLoan(@Valid @RequestBody ApplyLoanRequest request) {
        LoanResponse created = loanApplicationService.applyForLoan(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public LoanResponse getLoanById(@PathVariable Long id) {
        return loanApplicationService.getLoanById(id);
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

    @PatchMapping("/{id}/decision")
    public LoanResponse reviewLoan(
            @PathVariable Long id,
            @Valid @RequestBody LoanDecisionRequest request) {
        return loanApplicationService.reviewLoan(id, request);
    }
}
