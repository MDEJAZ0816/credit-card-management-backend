package com.application.ejaz.creditcard.transactionservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "transactions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_transaction_idempotency",
                        columnNames = {"customer_email", "idempotency_key"}
                )
        }
)
@Getter
@Setter
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // Logical reference to Card Service
    @Column(name = "card_id", nullable = false, length = 36)
    private String cardId;

    // Customer identity obtained from verified JWT
    @Column(name = "customer_email", nullable = false, length = 100)
    private String customerEmail;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    // PURCHASE or REFUND
    @Column(nullable = false, length = 20)
    private String transactionType;

    // PENDING, SUCCESS, FAILED, REFUNDED
    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(length = 150)
    private String merchantName;

    // Unique identifier for safely retrying requests
    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    // Reference to original transaction for refunds
    @Column(name = "original_transaction_id", length = 36)
    private String originalTransactionId;

    // NEW: Prevent lost updates during concurrent processing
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