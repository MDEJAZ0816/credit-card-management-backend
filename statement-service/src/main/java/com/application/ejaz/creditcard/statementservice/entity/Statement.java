package com.application.ejaz.creditcard.statementservice.entity;

import com.application.ejaz.creditcard.statementservice.dto.SimulateStatementRequest;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "statements", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"owner", "idempotency_key"}),
        @UniqueConstraint(columnNames = {"owner", "card_id", "cycle_start", "cycle_end"})
})
@Getter @NoArgsConstructor
public class Statement {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false, length = 255) private String owner;
    @Column(name = "card_id", nullable = false, length = 36) private String cardId;
    @Column(name = "idempotency_key", nullable = false, length = 128) private String idempotencyKey;
    @Column(name = "cycle_start", nullable = false) private LocalDate cycleStart;
    @Column(name = "cycle_end", nullable = false) private LocalDate cycleEnd;
    @Column(name = "due_date", nullable = false) private LocalDate dueDate;
    @Column(nullable = false, length = 3) private String currency;
    @Column(name = "opening_balance", nullable = false, precision = 17, scale = 2) private BigDecimal openingBalance;
    @Column(nullable = false, precision = 17, scale = 2) private BigDecimal purchases;
    @Column(nullable = false, precision = 17, scale = 2) private BigDecimal fees;
    @Column(nullable = false, precision = 17, scale = 2) private BigDecimal interest;
    @Column(nullable = false, precision = 17, scale = 2) private BigDecimal credits;
    @Column(nullable = false, precision = 17, scale = 2) private BigDecimal payments;
    @Column(name = "closing_balance", nullable = false, precision = 17, scale = 2) private BigDecimal closingBalance;
    @Column(name = "minimum_due", nullable = false, precision = 17, scale = 2) private BigDecimal minimumDue;
    @Column(name = "calculation_version", nullable = false, length = 32) private String calculationVersion;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Version private Long version;

    public static Statement simulate(String owner, String key, SimulateStatementRequest request) {
        Statement statement = new Statement();
        statement.id = UUID.randomUUID().toString();
        statement.owner = owner;
        statement.cardId = request.cardId().toString();
        statement.idempotencyKey = key;
        statement.cycleStart = request.cycleStart();
        statement.cycleEnd = request.cycleEnd();
        statement.dueDate = request.cycleEnd().plusDays(21);
        statement.currency = request.currency();
        statement.openingBalance = request.openingBalance().setScale(2);
        statement.purchases = total(request, LineType.PURCHASE);
        statement.fees = total(request, LineType.FEE);
        statement.interest = total(request, LineType.INTEREST);
        statement.credits = total(request, LineType.CREDIT);
        statement.payments = total(request, LineType.PAYMENT);
        statement.closingBalance = statement.openingBalance.add(statement.purchases).add(statement.fees)
                .add(statement.interest).subtract(statement.credits).subtract(statement.payments);
        statement.minimumDue = statement.closingBalance.max(BigDecimal.ZERO).multiply(new BigDecimal("0.10"))
                .setScale(2, RoundingMode.HALF_UP);
        statement.calculationVersion = "synthetic-v1";
        statement.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        return statement;
    }

    private static BigDecimal total(SimulateStatementRequest request, LineType type) {
        return request.lines().stream().filter(line -> line.type() == type).map(SimulateStatementRequest.Line::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2);
    }
}
