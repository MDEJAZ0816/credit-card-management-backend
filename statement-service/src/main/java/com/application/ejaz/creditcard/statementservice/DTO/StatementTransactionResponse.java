package com.application.ejaz.creditcard.statementservice.DTO;

import com.application.ejaz.creditcard.statementservice.entity.StatementTransaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StatementTransactionResponse(

        String id,
        String statementId,
        String transactionId,
        String cardId,
        String transactionType,
        String description,
        LocalDateTime transactionDate,
        BigDecimal amount,
        String currency,
        String entryType,
        String sourceStatus,
        LocalDateTime createdAt

) {

    public static StatementTransactionResponse from(
            StatementTransaction transaction
    ) {

        return new StatementTransactionResponse(
                transaction.getId(),
                transaction.getStatementId(),
                transaction.getTransactionId(),
                transaction.getCardId(),
                transaction.getTransactionType(),
                transaction.getDescription(),
                transaction.getTransactionDate(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getEntryType(),
                transaction.getSourceStatus(),
                transaction.getCreatedAt()
        );
    }
}