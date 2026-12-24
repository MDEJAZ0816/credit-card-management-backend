package com.application.ejaz.creditcard.rewardservice.entity;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "reward_accounts",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_reward_account_customer",
                        columnNames = "customer_email"
                )
        }
)
@Getter
@Setter
public class RewardAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // Customer identity from verified JWT
    @Column(
            name = "customer_email",
            nullable = false,
            length = 100,
            updatable = false
    )
    private String customerEmail;

    // Total points earned over account lifetime
    @Column(
            name = "total_earned_points",
            nullable = false
    )
    private long totalEarnedPoints = 0;

    // Total points redeemed
    @Column(
            name = "total_redeemed_points",
            nullable = false
    )
    private long totalRedeemedPoints = 0;

    // Total points expired
    @Column(
            name = "total_expired_points",
            nullable = false
    )
    private long totalExpiredPoints = 0;

    // Total points reversed
    @Column(
            name = "total_reversed_points",
            nullable = false
    )
    private long totalReversedPoints = 0;

    // Current available points
    @Column(
            name = "available_points",
            nullable = false
    )
    private long availablePoints = 0;

    // ACTIVE, SUSPENDED, CLOSED
    @Column(
            nullable = false,
            length = 20
    )
    private String status = "ACTIVE";

    // Optimistic locking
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