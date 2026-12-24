package com.application.ejaz.creditcard.rewardservice.DTO;

import com.application.ejaz.creditcard.rewardservice.entity.RewardRedemption;

import java.time.LocalDateTime;

public record RewardRedemptionResponse(

        String id,
        String rewardAccountId,
        long points,
        String redemptionType,
        String status,
        String idempotencyKey,
        String fulfillmentReference,
        String failureReason,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static RewardRedemptionResponse from(
            RewardRedemption redemption
    ) {

        return new RewardRedemptionResponse(
                redemption.getId(),
                redemption.getRewardAccountId(),
                redemption.getPoints(),
                redemption.getRedemptionType(),
                redemption.getStatus(),
                redemption.getIdempotencyKey(),
                redemption.getFulfillmentReference(),
                redemption.getFailureReason(),
                redemption.getCreatedAt(),
                redemption.getUpdatedAt()
        );
    }
}