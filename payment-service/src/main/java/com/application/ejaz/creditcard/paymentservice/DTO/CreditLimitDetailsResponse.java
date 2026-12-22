package com.application.ejaz.creditcard.paymentservice.DTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreditLimitDetailsResponse(

        String id,
        String cardId,
        BigDecimal totalLimit,
        BigDecimal usedLimit,
        BigDecimal reservedLimit,
        BigDecimal availableLimit,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}