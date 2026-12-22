package com.application.ejaz.creditcard.paymentservice.dto;

import com.application.ejaz.creditcard.paymentservice.entity.PaymentIntent;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(String id, String cardId, BigDecimal amount, String currency,
                              PaymentStatus status, String providerReference, boolean simulated,
                              Instant createdAt, Instant updatedAt) {
    public static PaymentResponse from(PaymentIntent payment) {
        return new PaymentResponse(payment.getId(), payment.getCardId(), payment.getAmount(),
                payment.getCurrency(), payment.getStatus(), payment.getProviderReference(),
                true, payment.getCreatedAt(), payment.getUpdatedAt());
    }
}
