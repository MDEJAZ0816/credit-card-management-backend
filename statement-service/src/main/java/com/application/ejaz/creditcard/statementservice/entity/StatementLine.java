package com.application.ejaz.creditcard.statementservice.entity;

import com.application.ejaz.creditcard.statementservice.dto.SimulateStatementRequest;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "statement_lines")
@Getter @NoArgsConstructor
public class StatementLine {
    @Id @Column(length = 36) private String id;
    @Column(name = "statement_id", nullable = false, length = 36) private String statementId;
    @Column(name = "line_number", nullable = false) private int lineNumber;
    @Column(name = "occurred_on", nullable = false) private LocalDate occurredOn;
    @Enumerated(EnumType.STRING) @Column(name = "line_type", nullable = false, length = 16) private LineType type;
    @Column(nullable = false, length = 60) private String description;
    @Column(nullable = false, precision = 17, scale = 2) private BigDecimal amount;

    public StatementLine(String statementId, int lineNumber, SimulateStatementRequest.Line line) {
        this.id = UUID.randomUUID().toString();
        this.statementId = statementId;
        this.lineNumber = lineNumber;
        this.occurredOn = line.occurredOn();
        this.type = line.type();
        this.description = line.description();
        this.amount = line.amount().setScale(2);
    }
}
