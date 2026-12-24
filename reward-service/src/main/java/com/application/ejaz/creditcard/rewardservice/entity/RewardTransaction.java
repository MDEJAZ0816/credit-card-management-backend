package com.application.ejaz.creditcard.rewardservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "reward_transactions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_reward_source_event",
                        columnNames = {
                                "source_type",
                                "source_reference",
                                "entry_type"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_reward_account_created",
                        columnList = "reward_account_id, created_at"
                ),
                @Index(
                        name = "idx_reward_customer_created",
                        columnList = "customer_email, created_at"
                )
        }
)
@Getter
@Setter
public class RewardTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // Logical reference to RewardAccount
    @Column(
            name = "reward_account_id",
            nullable = false,
            length = 36
    )
    private String rewardAccountId;

    // Customer identity
    @Column(
            name = "customer_email",
            nullable = false,
            length = 100
    )
    private String customerEmail;

    // EARN, REDEEM, REVERSE, EXPIRE
    @Column(
            name = "entry_type",
            nullable = false,
            length = 20
    )
    private String entryType;

    // Positive points represented by this ledger entry
    @Column(nullable = false)
    private long points;

    // PURCHASE, REDEMPTION, REFUND, EXPIRATION
    @Column(
            name = "source_type",
            nullable = false,
            length = 30
    )
    private String sourceType;

    // Original transaction, redemption, refund, or expiration reference
    @Column(
            name = "source_reference",
            nullable = false,
            length = 100
    )
    private String sourceReference;

    // Optional description for audit/history
    @Column(length = 255)
    private String description;

    // Optional expiry for earned points
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}