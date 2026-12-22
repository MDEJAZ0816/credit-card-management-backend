package com.application.ejaz.creditcard.limitsservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "limit_requests")
@Getter @NoArgsConstructor
public class LimitRequest {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false, length = 255) private String owner;
    @Column(name = "account_id", nullable = false, length = 36) private String accountId;
    @Column(name = "requested_limit", nullable = false, precision = 14, scale = 2) private BigDecimal requestedLimit;
    @Enumerated(EnumType.STRING) @Column(name = "request_type", nullable = false, length = 16) private RequestType requestType;
    @Column(name = "duration_days") private Integer durationDays;
    @Column(nullable = false, length = 120) private String reason;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private RequestStatus status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "resolved_at") private Instant resolvedAt;
    @Version private Long version;

    public static LimitRequest create(LimitAccount account, BigDecimal amount, RequestType type,
                                      Integer duration, String reason, Instant now) {
        LimitRequest request = new LimitRequest();
        request.id = UUID.randomUUID().toString();
        request.owner = account.getOwner();
        request.accountId = account.getId();
        request.requestedLimit = amount.setScale(2);
        request.requestType = type;
        request.durationDays = duration;
        request.reason = reason;
        request.status = RequestStatus.PENDING;
        request.createdAt = now;
        return request;
    }

    public void resolve(RequestStatus status, Instant now) {
        if (this.status != RequestStatus.PENDING || status == RequestStatus.PENDING) {
            throw new IllegalStateException("Invalid simulated request transition");
        }
        this.status = status;
        this.resolvedAt = now;
    }
}
