package com.application.ejaz.creditcard.limitsservice.entity;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class LimitAccountTest {
    @Test
    void temporaryLimitExpiresAtBoundaryWithoutChangingPermanentLimit() {
        Instant start = Instant.parse("2026-09-01T00:00:00Z");
        LimitAccount account = LimitAccount.create("owner@example.test", "card-id",
                new BigDecimal("1000.00"), new BigDecimal("200.00"));
        account.apply(new BigDecimal("1500.00"), RequestType.TEMPORARY, 2, start);
        assertEquals(new BigDecimal("1500.00"), account.currentLimit(start.plusSeconds(172799)));
        assertEquals(new BigDecimal("1000.00"), account.currentLimit(start.plusSeconds(172800)));
        assertFalse(account.temporaryActive(start.plusSeconds(172800)));
    }
}
