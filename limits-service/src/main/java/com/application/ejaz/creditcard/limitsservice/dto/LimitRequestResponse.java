package com.application.ejaz.creditcard.limitsservice.dto;

import com.application.ejaz.creditcard.limitsservice.entity.LimitRequest;
import com.application.ejaz.creditcard.limitsservice.entity.RequestStatus;
import com.application.ejaz.creditcard.limitsservice.entity.RequestType;
import java.math.BigDecimal;
import java.time.Instant;

public record LimitRequestResponse(String id, String accountId, BigDecimal requestedLimit, RequestType type,
        Integer durationDays, String reason, RequestStatus status, Instant createdAt, Instant resolvedAt, boolean simulated) {
    public static LimitRequestResponse from(LimitRequest request) {
        return new LimitRequestResponse(request.getId(), request.getAccountId(), request.getRequestedLimit(),
                request.getRequestType(), request.getDurationDays(), request.getReason(), request.getStatus(),
                request.getCreatedAt(), request.getResolvedAt(), true);
    }
}
