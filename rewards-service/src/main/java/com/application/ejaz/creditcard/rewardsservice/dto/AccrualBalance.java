package com.application.ejaz.creditcard.rewardsservice.dto;

import java.time.Instant;

public record AccrualBalance(String id, long points, long consumed, Instant expiresAt, Instant createdAt) {
    public long remaining() {
        return Math.subtractExact(points, consumed);
    }
}
