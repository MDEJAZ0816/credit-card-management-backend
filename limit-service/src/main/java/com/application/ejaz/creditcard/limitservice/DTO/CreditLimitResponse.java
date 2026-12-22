package com.application.ejaz.creditcard.limitservice.DTO;

import com.application.ejaz.creditcard.limitservice.entity.CreditLimit;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreditLimitResponse(

        String id,
        String cardId,
        BigDecimal totalLimit,
        BigDecimal usedLimit,
        BigDecimal reservedLimit,
        BigDecimal availableLimit,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static CreditLimitResponse from(CreditLimit creditLimit) {

        return new CreditLimitResponse(
                creditLimit.getId(),
                creditLimit.getCardId(),
                creditLimit.getTotalLimit(),
                creditLimit.getUsedLimit(),
                creditLimit.getReservedLimit(),
                creditLimit.getAvailableLimit(),
                creditLimit.getCreatedAt(),
                creditLimit.getUpdatedAt()
        );
    }
}