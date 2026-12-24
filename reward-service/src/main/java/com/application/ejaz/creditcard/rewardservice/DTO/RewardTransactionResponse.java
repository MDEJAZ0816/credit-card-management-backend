package com.application.ejaz.creditcard.rewardservice.DTO;

import com.application.ejaz.creditcard.rewardservice.entity.RewardTransaction;

import java.time.LocalDateTime;

public record RewardTransactionResponse(

        String id,
        String rewardAccountId,
        String entryType,
        long points,
        String sourceType,
        String sourceReference,
        String description,
        LocalDateTime expiresAt,
        LocalDateTime createdAt

) {

    public static RewardTransactionResponse from(
            RewardTransaction transaction
    ) {

        return new RewardTransactionResponse(
                transaction.getId(),
                transaction.getRewardAccountId(),
                transaction.getEntryType(),
                transaction.getPoints(),
                transaction.getSourceType(),
                transaction.getSourceReference(),
                transaction.getDescription(),
                transaction.getExpiresAt(),
                transaction.getCreatedAt()
        );
    }
}