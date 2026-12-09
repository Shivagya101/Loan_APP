package com.loanapp.dto;

import com.loanapp.entity.User;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String name,
        String email,
        BigDecimal monthlyIncome,
        Integer creditScore,
        LocalDateTime createdAt
) {
    public static UserResponse fromEntity(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getMonthlyIncome(),
                user.getCreditScore(),
                user.getCreatedAt()
        );
    }
}
