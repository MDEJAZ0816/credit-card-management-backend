package com.application.ejaz.creditcard.limitsservice.dto;

import com.application.ejaz.creditcard.limitsservice.entity.ControlType;
import com.application.ejaz.creditcard.limitsservice.entity.LimitHistory;
import java.math.BigDecimal;
import java.time.Instant;

public record LimitHistoryResponse(String action, String actor, String requestId, BigDecimal beforeLimit,
        BigDecimal afterLimit, Instant temporaryUntil, ControlType controlType, Boolean beforeEnabled,
        Boolean afterEnabled, Instant occurredAt, boolean simulated) {
    public static LimitHistoryResponse from(LimitHistory event) {
        return new LimitHistoryResponse(event.getAction(), event.getActor(), event.getRequestId(),
                event.getBeforeLimit(), event.getAfterLimit(), event.getTemporaryUntil(), event.getControlType(),
                event.getBeforeEnabled(), event.getAfterEnabled(), event.getOccurredAt(), true);
    }
}
