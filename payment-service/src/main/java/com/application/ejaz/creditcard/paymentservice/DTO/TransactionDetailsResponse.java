package com.application.ejaz.creditcard.paymentservice.DTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionDetailsResponse(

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
}