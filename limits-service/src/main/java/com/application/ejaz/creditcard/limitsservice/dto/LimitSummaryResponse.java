package com.application.ejaz.creditcard.limitsservice.dto;

import com.application.ejaz.creditcard.limitsservice.entity.LimitAccount;
import java.math.BigDecimal;
import java.time.Instant;

public record LimitSummaryResponse(String cardId, String currency, BigDecimal creditLimit,
        BigDecimal permanentLimit, BigDecimal usedAmount, BigDecimal availableCredit, Instant temporaryUntil,
        Controls controls, Instant asOf, boolean simulated) {
    public record Controls(boolean online, boolean contactless, boolean international, boolean cashAdvance) { }

    public static LimitSummaryResponse from(LimitAccount account, Instant now) {
        BigDecimal limit = account.currentLimit(now);
        return new LimitSummaryResponse(account.getCardId(), account.getCurrency(), limit, account.getPermanentLimit(),
                account.getUsedAmount(), limit.subtract(account.getUsedAmount()).max(BigDecimal.ZERO),
                account.temporaryActive(now) ? account.getTemporaryUntil() : null,
                new Controls(account.isOnlineEnabled(), account.isContactlessEnabled(),
                        account.isInternationalEnabled(), account.isCashAdvanceEnabled()), now, true);
    }
}
