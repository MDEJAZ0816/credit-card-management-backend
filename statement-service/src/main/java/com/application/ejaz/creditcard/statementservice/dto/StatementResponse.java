package com.application.ejaz.creditcard.statementservice.dto;

import com.application.ejaz.creditcard.statementservice.entity.Statement;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record StatementResponse(String id, String cardId, LocalDate cycleStart, LocalDate cycleEnd,
        LocalDate dueDate, String currency, BigDecimal openingBalance, BigDecimal purchases, BigDecimal fees,
        BigDecimal interest, BigDecimal credits, BigDecimal payments, BigDecimal closingBalance, BigDecimal minimumDue,
        String calculationVersion, boolean simulated, Instant createdAt) {
    public static StatementResponse from(Statement s) {
        return new StatementResponse(s.getId(), s.getCardId(), s.getCycleStart(), s.getCycleEnd(), s.getDueDate(),
                s.getCurrency(), s.getOpeningBalance(), s.getPurchases(), s.getFees(), s.getInterest(), s.getCredits(),
                s.getPayments(), s.getClosingBalance(), s.getMinimumDue(), s.getCalculationVersion(), true, s.getCreatedAt());
    }
}
