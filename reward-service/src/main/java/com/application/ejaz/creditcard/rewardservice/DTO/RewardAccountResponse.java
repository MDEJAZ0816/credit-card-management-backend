package com.application.ejaz.creditcard.rewardservice.DTO;

import com.application.ejaz.creditcard.rewardservice.entity.RewardAccount;

import java.time.LocalDateTime;

public record RewardAccountResponse(

        String id,
        long totalEarnedPoints,
        long totalRedeemedPoints,
        long totalExpiredPoints,
        long totalReversedPoints,
        long availablePoints,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static RewardAccountResponse from(
            RewardAccount account
    ) {

        return new RewardAccountResponse(
                account.getId(),
                account.getTotalEarnedPoints(),
                account.getTotalRedeemedPoints(),
                account.getTotalExpiredPoints(),
                account.getTotalReversedPoints(),
                account.getAvailablePoints(),
                account.getStatus(),
                account.getCreatedAt(),
                account.getUpdatedAt()
        );
    }
}