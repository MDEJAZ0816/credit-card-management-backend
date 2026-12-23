package com.application.ejaz.creditcard.statementservice.DTO;

import com.application.ejaz.creditcard.statementservice.entity.CreditCardStatement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record CreditCardStatementResponse(

        String id,
        String cardId,
        LocalDate cycleStartDate,
        LocalDate cycleEndDate,
        LocalDate statementDate,
        LocalDate paymentDueDate,
        BigDecimal openingBalance,
        BigDecimal totalPurchases,
        BigDecimal totalPayments,
        BigDecimal totalCredits,
        BigDecimal closingBalance,
        BigDecimal amountDue,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static CreditCardStatementResponse from(
            CreditCardStatement statement
    ) {

        return new CreditCardStatementResponse(
                statement.getId(),
                statement.getCardId(),
                statement.getCycleStartDate(),
                statement.getCycleEndDate(),
                statement.getStatementDate(),
                statement.getPaymentDueDate(),
                statement.getOpeningBalance(),
                statement.getTotalPurchases(),
                statement.getTotalPayments(),
                statement.getTotalCredits(),
                statement.getClosingBalance(),
                statement.getAmountDue(),
                statement.getStatus(),
                statement.getCreatedAt(),
                statement.getUpdatedAt()
        );
    }
}