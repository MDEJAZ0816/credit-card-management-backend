package com.application.ejaz.creditcard.limitsservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "limit_history")
@Getter @NoArgsConstructor
public class LimitHistory {
    @Id @Column(length = 36) private String id;
    @Column(name = "account_id", nullable = false, length = 36) private String accountId;
    @Column(nullable = false, length = 255) private String actor;
    @Column(nullable = false, length = 32) private String action;
    @Column(name = "request_id", length = 36) private String requestId;
    @Column(name = "before_limit", precision = 14, scale = 2) private BigDecimal beforeLimit;
    @Column(name = "after_limit", precision = 14, scale = 2) private BigDecimal afterLimit;
    @Column(name = "temporary_until") private Instant temporaryUntil;
    @Enumerated(EnumType.STRING) @Column(name = "control_type", length = 24) private ControlType controlType;
    @Column(name = "before_enabled") private Boolean beforeEnabled;
    @Column(name = "after_enabled") private Boolean afterEnabled;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;

    private static LimitHistory event(LimitAccount account, String actor, String action, Instant now) {
        LimitHistory event = new LimitHistory();
        event.id = UUID.randomUUID().toString();
        event.accountId = account.getId();
        event.actor = actor;
        event.action = action;
        event.occurredAt = now;
        return event;
    }

    public static LimitHistory limit(LimitAccount account, String actor, String action, String requestId,
                                     BigDecimal before, BigDecimal after, Instant until, Instant now) {
        LimitHistory event = event(account, actor, action, now);
        event.requestId = requestId;
        event.beforeLimit = before;
        event.afterLimit = after;
        event.temporaryUntil = until;
        return event;
    }

    public static LimitHistory control(LimitAccount account, String actor, ControlType type,
                                       boolean before, boolean after, Instant now) {
        LimitHistory event = event(account, actor, "CONTROL_CHANGED", now);
        event.controlType = type;
        event.beforeEnabled = before;
        event.afterEnabled = after;
        return event;
    }
}
