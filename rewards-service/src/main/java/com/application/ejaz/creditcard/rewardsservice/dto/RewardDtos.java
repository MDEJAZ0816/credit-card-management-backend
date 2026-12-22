package com.application.ejaz.creditcard.rewardsservice.dto;

import com.application.ejaz.creditcard.rewardsservice.entity.EntryType;
import com.application.ejaz.creditcard.rewardsservice.entity.RewardEntry;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public final class RewardDtos {
    private RewardDtos() { }

    public record AccountRequest(@NotNull UUID cardId) { }
    public record AccrualRequest(@NotNull UUID cardId, @NotNull UUID transactionId) { }
    public record RedemptionRequest(@NotNull UUID cardId, @NotNull CatalogueItem item) { }
    public enum CatalogueItem {
        SAMPLE_DONATION(100), SAMPLE_VOUCHER(500);
        private final long cost;
        CatalogueItem(long cost) { this.cost = cost; }
        public long cost() { return cost; }
    }
    public record CommandResponse(String id, String status, boolean simulated) { }
    public record BalanceResponse(String cardId, long availablePoints, boolean simulated, String ruleVersion) { }
    public record LedgerResponse(String id, EntryType type, long points, String transactionId,
                                 String relatedEntryId, String catalogueItem, String ruleVersion,
                                 Instant expiresAt, Instant createdAt, boolean simulated) {
        public static LedgerResponse from(RewardEntry e) {
            return new LedgerResponse(e.getId(), e.getType(), e.getPoints(), e.getTransactionId(),
                    e.getRelatedEntryId(), e.getCatalogueItem(), e.getRuleVersion(), e.getExpiresAt(), e.getCreatedAt(), true);
        }
    }
    public record CatalogueResponse(CatalogueItem item, long points, boolean simulated) { }
}
