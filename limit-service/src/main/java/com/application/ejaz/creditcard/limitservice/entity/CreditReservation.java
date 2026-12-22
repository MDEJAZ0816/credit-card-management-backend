package com.application.ejaz.creditcard.limitservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "credit_reservations",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_reservation_transaction",
                        columnNames = "transaction_id"
                )
        }
)
@Getter
@Setter
public class CreditReservation {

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

    // Customer who owns the card
    @Column(
            name = "customer_email",
            nullable = false,
            length = 100
    )
    private String customerEmail;

    // Amount reserved for the transaction
    @Column(
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal amount;

    // RESERVED, RELEASED, or CAPTURED
    @Column(
            nullable = false,
            length = 20
    )
    private String status = "RESERVED";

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