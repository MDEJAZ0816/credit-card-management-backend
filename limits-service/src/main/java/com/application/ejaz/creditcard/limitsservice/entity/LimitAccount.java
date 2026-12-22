package com.application.ejaz.creditcard.limitsservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "limit_accounts", uniqueConstraints = @UniqueConstraint(columnNames = "card_id"))
@Getter @NoArgsConstructor
public class LimitAccount {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false, length = 255) private String owner;
    @Column(name = "card_id", nullable = false, length = 36) private String cardId;
    @Column(nullable = false, length = 3) private String currency;
    @Column(name = "permanent_limit", nullable = false, precision = 14, scale = 2) private BigDecimal permanentLimit;
    @Column(name = "used_amount", nullable = false, precision = 14, scale = 2) private BigDecimal usedAmount;
    @Column(name = "temporary_limit", precision = 14, scale = 2) private BigDecimal temporaryLimit;
    @Column(name = "temporary_until") private Instant temporaryUntil;
    @Column(name = "online_enabled", nullable = false) private boolean onlineEnabled;
    @Column(name = "contactless_enabled", nullable = false) private boolean contactlessEnabled;
    @Column(name = "international_enabled", nullable = false) private boolean internationalEnabled;
    @Column(name = "cash_advance_enabled", nullable = false) private boolean cashAdvanceEnabled;
    @Version private Long version;

    public static LimitAccount create(String owner, String cardId, BigDecimal limit, BigDecimal used) {
        LimitAccount account = new LimitAccount();
        account.id = UUID.randomUUID().toString();
        account.owner = owner;
        account.cardId = cardId;
        account.currency = "USD";
        account.permanentLimit = limit.setScale(2);
        account.usedAmount = used.setScale(2);
        account.onlineEnabled = true;
        account.contactlessEnabled = true;
        return account;
    }

    public boolean temporaryActive(Instant now) {
        return temporaryUntil != null && temporaryUntil.isAfter(now);
    }

    public BigDecimal currentLimit(Instant now) {
        return temporaryActive(now) ? temporaryLimit : permanentLimit;
    }

    public void apply(BigDecimal newLimit, RequestType type, Integer durationDays, Instant now) {
        if (type == RequestType.TEMPORARY) {
            temporaryLimit = newLimit;
            temporaryUntil = now.plusSeconds(durationDays * 86400L);
        } else {
            permanentLimit = newLimit;
            temporaryLimit = null;
            temporaryUntil = null;
        }
    }

    public boolean control(ControlType type) {
        return switch (type) {
            case ONLINE -> onlineEnabled;
            case CONTACTLESS -> contactlessEnabled;
            case INTERNATIONAL -> internationalEnabled;
            case CASH_ADVANCE -> cashAdvanceEnabled;
        };
    }

    public void setControl(ControlType type, boolean enabled) {
        switch (type) {
            case ONLINE -> onlineEnabled = enabled;
            case CONTACTLESS -> contactlessEnabled = enabled;
            case INTERNATIONAL -> internationalEnabled = enabled;
            case CASH_ADVANCE -> cashAdvanceEnabled = enabled;
        }
    }
}
