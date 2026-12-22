package com.application.ejaz.creditcard.rewardsservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import java.time.Instant;
import java.util.UUID;

@Entity
@Immutable
@Table(name = "reward_entries", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"transaction_id", "entry_type"}),
        @UniqueConstraint(columnNames = {"account_id", "related_entry_id", "entry_type"})
})
@Getter @NoArgsConstructor
public class RewardEntry {
    @Id @Column(length = 36) private String id;
    @Column(name = "account_id", nullable = false, length = 36) private String accountId;
    @Enumerated(EnumType.STRING) @Column(name = "entry_type", nullable = false, length = 16) private EntryType type;
    @Column(nullable = false) private long points;
    @Column(name = "transaction_id", length = 36) private String transactionId;
    @Column(name = "related_entry_id", length = 36) private String relatedEntryId;
    @Column(name = "catalogue_item", length = 32) private String catalogueItem;
    @Column(name = "rule_version", nullable = false, length = 32) private String ruleVersion;
    @Column(name = "expires_at") private Instant expiresAt;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Version private Long version;

    private static RewardEntry entry(String accountId, EntryType type, long points, Instant now) {
        RewardEntry entry = new RewardEntry();
        entry.id = UUID.randomUUID().toString();
        entry.accountId = accountId;
        entry.type = type;
        entry.points = points;
        entry.ruleVersion = "synthetic-v1";
        entry.createdAt = now;
        return entry;
    }

    public static RewardEntry accrual(String accountId, String transactionId, long points, Instant now) {
        RewardEntry entry = entry(accountId, EntryType.ACCRUAL, points, now);
        entry.transactionId = transactionId;
        entry.expiresAt = now.plusSeconds(365L * 86400);
        return entry;
    }

    public static RewardEntry redemption(String accountId, String item, long points, Instant now) {
        RewardEntry entry = entry(accountId, EntryType.REDEMPTION, -points, now);
        entry.catalogueItem = item;
        return entry;
    }

    public static RewardEntry debit(String accountId, EntryType type, String originalId, long points, Instant now) {
        if (type != EntryType.REVERSAL && type != EntryType.EXPIRY) throw new IllegalArgumentException("Invalid entry type");
        RewardEntry entry = entry(accountId, type, -points, now);
        entry.relatedEntryId = originalId;
        return entry;
    }
}
