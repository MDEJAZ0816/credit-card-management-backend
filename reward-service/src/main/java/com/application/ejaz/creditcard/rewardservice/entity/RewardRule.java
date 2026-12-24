package com.application.ejaz.creditcard.rewardservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "reward_rules",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_reward_rule_code",
                        columnNames = "rule_code"
                )
        },
        indexes = {
                @Index(
                        name = "idx_reward_rule_active",
                        columnList = "active, effective_from, effective_to"
                )
        }
)
@Getter
@Setter
public class RewardRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // Unique business identifier, e.g. STANDARD_PURCHASE
    @Column(
            name = "rule_code",
            nullable = false,
            unique = true,
            length = 50
    )
    private String ruleCode;

    @Column(
            nullable = false,
            length = 150
    )
    private String name;

    @Column(length = 255)
    private String description;

    // Eligible transaction type, initially PURCHASE
    @Column(
            name = "transaction_type",
            nullable = false,
            length = 30
    )
    private String transactionType = "PURCHASE";

    // Eligible currency
    @Column(
            nullable = false,
            length = 3
    )
    private String currency = "INR";

    // Points awarded for each qualifying amount unit
    @Column(
            name = "points_per_unit",
            nullable = false
    )
    private long pointsPerUnit;

    // Spending amount required to earn pointsPerUnit
    @Column(
            name = "amount_per_unit",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal amountPerUnit;

    // Minimum eligible purchase amount
    @Column(
            name = "minimum_transaction_amount",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal minimumTransactionAmount = BigDecimal.ZERO;

    // Maximum points awarded per transaction; null = no cap
    @Column(name = "maximum_points_per_transaction")
    private Long maximumPointsPerTransaction;

    // Point expiry period; null = no configured expiry
    @Column(name = "expiry_days")
    private Integer expiryDays;

    // Inclusive start of rule validity
    @Column(
            name = "effective_from",
            nullable = false
    )
    private LocalDateTime effectiveFrom;

    // Exclusive end of rule validity; null = open-ended
    @Column(name = "effective_to")
    private LocalDateTime effectiveTo;

    @Column(nullable = false)
    private boolean active = false;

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