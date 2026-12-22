package com.application.ejaz.creditcard.paymentservice.DTO;

public record ProcessingResult(
        String paymentId,
        String transactionId,
        String reservationId,
        boolean approved,
        String processorReference,
        String failureReason
) {
}