package com.application.ejaz.creditcard.rewardservice.DTO;

public record ServiceTokenRequest(

        String serviceName,
        String audience,
        String permission

) {

    public static ServiceTokenRequest forTransactionRewardRead() {

        return new ServiceTokenRequest(
                "reward-service",
                "transaction-service",
                "TRANSACTION_REWARD_READ"
        );
    }
}