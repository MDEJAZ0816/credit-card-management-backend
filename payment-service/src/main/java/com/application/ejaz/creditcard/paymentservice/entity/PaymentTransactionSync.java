package com.application.ejaz.creditcard.paymentservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "payment_transaction_sync",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_transaction_sync_payment",
                        columnNames = "payment_id"
                ),
                @UniqueConstraint(
                        name = "uk_payment_transaction_sync_transaction",
                        columnNames = "transaction_id"
                )
        }
)
@Getter
@Setter
public class PaymentTransactionSync {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // Logical reference to Payment Service
    @Column(
            name = "payment_id",
            nullable = false,
            length = 36
    )
    private String paymentId;

    // Logical reference to Transaction Service
    @Column(
            name = "transaction_id",
            nullable = false,
            length = 36
    )
    private String transactionId;

    // PENDING, IN_PROGRESS, SYNCED, RETRY_REQUIRED
    @Column(
            nullable = false,
            length = 30
    )
    private String status = "PENDING";

    // Number of synchronization attempts
    @Column(
            name = "attempt_count",
            nullable = false
    )
    private int attemptCount = 0;

    // Time of most recent synchronization attempt
    @Column(name = "last_attempt_at")
    private LocalDateTime lastAttemptAt;

    // Last synchronization error, if any
    @Column(name = "last_error", length = 500)
    private String lastError;

    // Time when synchronization was confirmed
    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    // Prevent concurrent updates from overwriting each other
    @Version
    private Long version;

    @Column(
            nullable = false,
            updatable = false
    )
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