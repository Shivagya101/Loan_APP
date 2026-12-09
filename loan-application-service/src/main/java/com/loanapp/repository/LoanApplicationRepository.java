package com.loanapp.repository;

import com.loanapp.entity.LoanApplication;
import com.loanapp.entity.LoanStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {

    List<LoanApplication> findByUserId(Long userId);

    Page<LoanApplication> findByStatus(LoanStatus status, Pageable pageable);

    @Query("SELECT loan FROM LoanApplication loan WHERE loan.status = :status AND loan.requestedAmount >= :minAmount")
    Page<LoanApplication> findByStatusAndMinAmount(
            @Param("status") LoanStatus status,
            @Param("minAmount") BigDecimal minAmount,
            Pageable pageable);

    @Query("SELECT COALESCE(SUM(loan.requestedAmount), 0) FROM LoanApplication loan WHERE loan.userId = :userId AND loan.status = com.loanapp.entity.LoanStatus.APPROVED")
    BigDecimal sumApprovedAmountByUserId(@Param("userId") Long userId);
}
