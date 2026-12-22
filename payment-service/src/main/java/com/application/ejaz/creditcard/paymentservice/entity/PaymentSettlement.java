package com.application.ejaz.creditcard.paymentservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "payment_settlements",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_settlement_payment",
                        columnNames = "payment_id"
                ),
                @UniqueConstraint(
                        name = "uk_settlement_transaction",
                        columnNames = "transaction_id"
                )
        }
)
@Getter
@Setter
public class PaymentSettlement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // Logical reference to Payment Service
    @Column(name = "payment_id", nullable = false, length = 36)
    private String paymentId;

    // Logical reference to Transaction Service
    @Column(name = "transaction_id", nullable = false, length = 36)
    private String transactionId;

    // Logical reference to Limit Service reservation
    @Column(name = "reservation_id", nullable = false, length = 36)
    private String reservationId;

    // PREPARED, CAPTURE_PENDING, CAPTURED,
    // RELEASE_PENDING, RELEASED, RECONCILIATION_REQUIRED
    @Column(nullable = false, length = 40)
    private String status = "PREPARED";

    // SUCCESS or FAILED, based on the simulated processor result
    @Column(name = "processing_outcome", nullable = false, length = 20)
    private String processingOutcome;

    @Column(name = "processor_reference", length = 100)
    private String processorReference;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    // Records the most recent settlement attempt
    @Column(name = "last_attempt_at")
    private LocalDateTime lastAttemptAt;

    // Records when settlement was completed
    @Column(name = "completed_at")
    private LocalDateTime completedAt;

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