package com.application.ejaz.creditcard.rewardservice.DTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionVerificationResponse(

        String transactionId,
        String cardId,
        String customerEmail,
        BigDecimal amount,
        String currency,
        String transactionType,
        String status,
        String merchantName,
        String originalTransactionId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public boolean isEligiblePurchase() {

        return "PURCHASE".equals(transactionType)
                && "SUCCESS".equals(status)
                && amount != null
                && amount.signum() > 0
                && "INR".equals(currency)
                && transactionId != null
                && !transactionId.isBlank()
                && customerEmail != null
                && !customerEmail.isBlank();
    }
}