package com.application.ejaz.creditcard.statementservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "credit_card_statements",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_statement_card_cycle",
                        columnNames = {
                                "card_id",
                                "cycle_start_date",
                                "cycle_end_date"
                        }
                )
        }
)
@Getter
@Setter
public class CreditCardStatement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // Logical reference to Card Service
    @Column(name = "card_id", nullable = false, length = 36)
    private String cardId;

    // Customer identity from verified card ownership
    @Column(name = "customer_email", nullable = false, length = 100)
    private String customerEmail;

    // Billing cycle
    @Column(name = "cycle_start_date", nullable = false)
    private LocalDate cycleStartDate;

    @Column(name = "cycle_end_date", nullable = false)
    private LocalDate cycleEndDate;

    // Statement generation date
    @Column(name = "statement_date", nullable = false)
    private LocalDate statementDate;

    // Payment due date
    @Column(name = "payment_due_date", nullable = false)
    private LocalDate paymentDueDate;

    // Opening outstanding balance
    @Column(
            name = "opening_balance",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal openingBalance = BigDecimal.ZERO;

    // Completed purchases within the billing cycle
    @Column(
            name = "total_purchases",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal totalPurchases = BigDecimal.ZERO;

    // Confirmed repayments within the billing cycle
    @Column(
            name = "total_payments",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal totalPayments = BigDecimal.ZERO;

    // Refunds and other credits
    @Column(
            name = "total_credits",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal totalCredits = BigDecimal.ZERO;

    // Closing balance = opening + purchases - payments - credits
    @Column(
            name = "closing_balance",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal closingBalance = BigDecimal.ZERO;

    // Amount due for the billing cycle
    @Column(
            name = "amount_due",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal amountDue = BigDecimal.ZERO;

    // DRAFT, GENERATED, PAID, PARTIALLY_PAID
    @Column(nullable = false, length = 30)
    private String status = "DRAFT";

    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}