package com.loanapp.loan.repository;

import com.loanapp.loan.entity.LoanApplication;
import com.loanapp.loan.entity.LoanStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {

    // Derived query method
    List<LoanApplication> findByUserId(Long userId);

    // Derived query with pagination & sorting
    Page<LoanApplication> findByStatus(LoanStatus status, Pageable pageable);

    // JPQL @Query (queries the Java Entity)
    @Query("SELECT l FROM LoanApplication l WHERE l.status = :status AND l.requestedAmount >= :minAmount")
    Page<LoanApplication> findByStatusAndMinAmount(
            @Param("status") LoanStatus status,
            @Param("minAmount") BigDecimal minAmount,
            Pageable pageable);

    // Native SQL @Query (queries raw MySQL table & column names directly)
    @Query(
            value = "SELECT COALESCE(SUM(requested_amount), 0) FROM loan_applications WHERE user_id = :userId AND status = 'APPROVED'",
            nativeQuery = true
    )
    BigDecimal sumApprovedAmountByUserId(@Param("userId") Long userId);
}
