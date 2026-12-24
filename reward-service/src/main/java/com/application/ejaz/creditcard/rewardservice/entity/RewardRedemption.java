package com.application.ejaz.creditcard.rewardservice.entity;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "reward_redemptions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_reward_redemption_idempotency",
                        columnNames = {
                                "customer_email",
                                "idempotency_key"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_reward_redemption_customer",
                        columnList = "customer_email, created_at"
                )
        }
)
@Getter
@Setter
public class RewardRedemption {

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

    // Customer identity from authenticated JWT
    @Column(
            name = "customer_email",
            nullable = false,
            length = 100
    )
    private String customerEmail;

    // Number of points requested for redemption
    @Column(
            name = "points",
            nullable = false
    )
    private long points;

    // CASHBACK, VOUCHER, GIFT_CARD
    @Column(
            name = "redemption_type",
            nullable = false,
            length = 30
    )
    private String redemptionType;

    // PENDING, COMPLETED, FAILED, CANCELLED
    @Column(
            name = "status",
            nullable = false,
            length = 20
    )
    private String status = "PENDING";

    // Idempotency key supplied for the logical redemption request
    @Column(
            name = "idempotency_key",
            nullable = false,
            length = 100
    )
    private String idempotencyKey;

    // Reference from an external fulfillment provider
    @Column(
            name = "fulfillment_reference",
            length = 100
    )
    private String fulfillmentReference;

    // Reason for failed/cancelled redemption
    @Column(
            name = "failure_reason",
            length = 255
    )
    private String failureReason;

    @Version
    private Long version;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private LocalDateTime updatedAt;

    @PrePersist
    public void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}