package com.application.ejaz.creditcard.paymentservice.DTO;

import com.application.ejaz.creditcard.paymentservice.entity.Payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(

        String id,
        String transactionId,
        String cardId,
        BigDecimal amount,
        String currency,
        String status,
        String processorType,
        String processorReference,
        String failureReason,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static PaymentResponse from(Payment payment) {

        return new PaymentResponse(
                payment.getId(),
                payment.getTransactionId(),
                payment.getCardId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus(),
                payment.getProcessorType(),
                payment.getProcessorReference(),
                payment.getFailureReason(),
                payment.getCreatedAt(),
                payment.getUpdatedAt()
        );
    }
}