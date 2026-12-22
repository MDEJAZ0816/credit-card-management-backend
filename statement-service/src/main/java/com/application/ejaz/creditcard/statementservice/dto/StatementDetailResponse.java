package com.application.ejaz.creditcard.statementservice.dto;

import com.application.ejaz.creditcard.statementservice.entity.LineType;
import com.application.ejaz.creditcard.statementservice.entity.StatementLine;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record StatementDetailResponse(StatementResponse statement, List<Line> lines) {
    public record Line(LocalDate occurredOn, LineType type, String description, BigDecimal amount) {
        public static Line from(StatementLine line) {
            return new Line(line.getOccurredOn(), line.getType(), line.getDescription(), line.getAmount());
        }
    }
}
