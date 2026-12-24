package com.application.ejaz.creditcard.transactionservice.dto;

import com.application.ejaz.creditcard.transactionservice.entity.Transaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RewardTransactionVerificationResponse(

        String transactionId,
        String cardId,
        String customerEmail,
        BigDecimal amount,
        String currency,
        String transactionType,
        String status,
        String merchantName,
        String originalTransactionId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static RewardTransactionVerificationResponse from(
            Transaction transaction
    ) {

        return new RewardTransactionVerificationResponse(
                transaction.getId(),
                transaction.getCardId(),
                transaction.getCustomerEmail(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getTransactionType(),
                transaction.getStatus(),
                transaction.getMerchantName(),
                transaction.getOriginalTransactionId(),
                transaction.getCreatedAt(),
                transaction.getUpdatedAt()
        );
    }
}
