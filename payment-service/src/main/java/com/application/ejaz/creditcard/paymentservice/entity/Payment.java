package com.application.ejaz.creditcard.paymentservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "payments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_transaction",
                        columnNames = "transaction_id"
                )
        }
)
@Getter
@Setter
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // Logical reference to Transaction Service
    @Column(
            name = "transaction_id",
            nullable = false,
            length = 36
    )
    private String transactionId;

    // Logical reference to Card Service
    @Column(
            name = "card_id",
            nullable = false,
            length = 36
    )
    private String cardId;

    // Customer identity from verified transaction information
    @Column(
            name = "customer_email",
            nullable = false,
            length = 100
    )
    private String customerEmail;

    @Column(
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    // PENDING, SUCCESS, FAILED
    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    // SIMULATED for local development
    @Column(
            name = "processor_type",
            nullable = false,
            length = 30
    )
    private String processorType = "SIMULATED";

    // Reference returned by the simulated processor
    @Column(
            name = "processor_reference",
            length = 100
    )
    private String processorReference;

    // Failure information when processing fails
    @Column(
            name = "failure_reason",
            length = 255
    )
    private String failureReason;

    // Prevent lost updates during concurrent processing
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