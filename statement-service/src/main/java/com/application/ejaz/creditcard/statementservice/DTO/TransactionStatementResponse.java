package com.application.ejaz.creditcard.statementservice.DTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionStatementResponse(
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
