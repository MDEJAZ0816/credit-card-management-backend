package com.application.ejaz.creditcard.limitservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "credit_limits",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_credit_limit_card",
                        columnNames = "card_id"
                )
        }
)
@Getter
@Setter
public class CreditLimit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // Logical reference to Card Service
    @Column(name = "card_id", nullable = false, length = 36)
    private String cardId;

    // Customer identity from Card Service / verified JWT
    @Column(name = "customer_email", nullable = false, length = 100)
    private String customerEmail;

    // Maximum credit assigned to the card
    @Column(
            name = "total_limit",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal totalLimit = BigDecimal.ZERO;

    // Credit already consumed by completed transactions
    @Column(
            name = "used_limit",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal usedLimit = BigDecimal.ZERO;

    // Credit temporarily reserved for pending transactions
    @Column(
            name = "reserved_limit",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal reservedLimit = BigDecimal.ZERO;

    // Available credit = total - used - reserved
    @Column(
            name = "available_limit",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal availableLimit = BigDecimal.ZERO;

    // Prevent concurrent updates from overwriting each other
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