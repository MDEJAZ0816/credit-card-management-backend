package com.application.ejaz.creditcard.paymentservice.DTO;

import com.application.ejaz.creditcard.paymentservice.entity.Payment;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentSettlement;

import java.math.BigDecimal;

public record PaymentVerificationResponse(

        String paymentId,
        String transactionId,
        String cardId,
        String customerEmail,
        BigDecimal amount,
        String currency,
        String status,
        String settlementStatus

) {

    public static PaymentVerificationResponse from(
            Payment payment,
            PaymentSettlement settlement
    ) {

        return new PaymentVerificationResponse(
                payment.getId(),
                payment.getTransactionId(),
                payment.getCardId(),
                payment.getCustomerEmail(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus(),
                settlement.getStatus()
        );
    }
}