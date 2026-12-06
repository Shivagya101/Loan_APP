package com.loanapp.client;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record UserClientResponse(
        Long id,
        String name,
        String email,
        BigDecimal monthlyIncome,
        Integer creditScore,
        LocalDateTime createdAt
) {
}
