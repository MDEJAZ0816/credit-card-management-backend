package com.application.ejaz.creditcard.transactionservice.dto;

import com.application.ejaz.creditcard.transactionservice.entity.Transaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(

        String id,
        String cardId,
        BigDecimal amount,
        String currency,
        String transactionType,
        String status,
        String merchantName,
        String originalTransactionId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static TransactionResponse from(Transaction transaction) {

        return new TransactionResponse(
                transaction.getId(),
                transaction.getCardId(),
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