package com.application.ejaz.creditcard.paymentservice.DTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreditReservationDetailsResponse(

        String id,
        String transactionId,
        String cardId,
        String customerEmail,
        BigDecimal amount,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public boolean isValidForPayment(
            String expectedTransactionId,
            String expectedCardId,
            String expectedCustomerEmail,
            BigDecimal expectedAmount
    ) {

        return transactionId != null
                && transactionId.equals(expectedTransactionId)
                && cardId != null
                && cardId.equals(expectedCardId)
                && customerEmail != null
                && customerEmail.equals(expectedCustomerEmail)
                && amount != null
                && expectedAmount != null
                && amount.compareTo(expectedAmount) == 0
                && "RESERVED".equals(status);
    }
}