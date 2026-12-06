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

    @Query("SELECT l FROM LoanApplication l WHERE l.status = :status AND l.requestedAmount >= :minAmount")
    Page<LoanApplication> findByStatusAndMinAmount(
            @Param("status") LoanStatus status,
            @Param("minAmount") BigDecimal minAmount,
            Pageable pageable);

    @Query(
            value = "SELECT COALESCE(SUM(requested_amount), 0) FROM loan_applications WHERE user_id = :userId AND status = 'APPROVED'",
            nativeQuery = true
    )
    BigDecimal sumApprovedAmountByUserId(@Param("userId") Long userId);
}
