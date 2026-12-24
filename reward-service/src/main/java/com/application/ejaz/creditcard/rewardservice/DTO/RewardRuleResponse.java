package com.application.ejaz.creditcard.rewardservice.DTO;

import com.application.ejaz.creditcard.rewardservice.entity.RewardRule;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RewardRuleResponse(

        String id,
        String ruleCode,
        String name,
        String description,
        String transactionType,
        String currency,
        long pointsPerUnit,
        BigDecimal amountPerUnit,
        BigDecimal minimumTransactionAmount,
        Long maximumPointsPerTransaction,
        Integer expiryDays,
        LocalDateTime effectiveFrom,
        LocalDateTime effectiveTo,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static RewardRuleResponse from(
            RewardRule rule
    ) {

        return new RewardRuleResponse(
                rule.getId(),
                rule.getRuleCode(),
                rule.getName(),
                rule.getDescription(),
                rule.getTransactionType(),
                rule.getCurrency(),
                rule.getPointsPerUnit(),
                rule.getAmountPerUnit(),
                rule.getMinimumTransactionAmount(),
                rule.getMaximumPointsPerTransaction(),
                rule.getExpiryDays(),
                rule.getEffectiveFrom(),
                rule.getEffectiveTo(),
                rule.isActive(),
                rule.getCreatedAt(),
                rule.getUpdatedAt()
        );
    }
}