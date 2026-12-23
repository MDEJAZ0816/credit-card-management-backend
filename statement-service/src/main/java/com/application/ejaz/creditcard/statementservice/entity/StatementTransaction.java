package com.application.ejaz.creditcard.statementservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "statement_transactions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_statement_transaction",
                        columnNames = {
                                "statement_id",
                                "transaction_id"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_statement_transactions_statement",
                        columnList = "statement_id"
                )
        }
)
@Getter
@Setter
public class StatementTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // Logical reference to CreditCardStatement
    @Column(
            name = "statement_id",
            nullable = false,
            length = 36
    )
    private String statementId;

    // Logical reference to Transaction Service
    @Column(
            name = "transaction_id",
            nullable = false,
            length = 36
    )
    private String transactionId;

    // Card associated with the transaction
    @Column(
            name = "card_id",
            nullable = false,
            length = 36
    )
    private String cardId;

    // PURCHASE, REFUND, REPAYMENT, ADJUSTMENT
    @Column(
            name = "transaction_type",
            nullable = false,
            length = 30
    )
    private String transactionType;

    // Merchant or transaction description
    @Column(
            name = "description",
            length = 200
    )
    private String description;

    // Original transaction date
    @Column(
            name = "transaction_date",
            nullable = false
    )
    private LocalDateTime transactionDate;

    // Amount represented by this line item
    @Column(
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal amount;

    @Column(
            nullable = false,
            length = 3
    )
    private String currency = "INR";

    // DEBIT or CREDIT
    @Column(
            name = "entry_type",
            nullable = false,
            length = 10
    )
    private String entryType;

    // Original transaction status at statement generation
    @Column(
            name = "source_status",
            nullable = false,
            length = 20
    )
    private String sourceStatus;

    @Column(
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}