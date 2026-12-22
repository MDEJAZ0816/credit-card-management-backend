package com.application.ejaz.creditcard.paymentservice.dto;

import com.application.ejaz.creditcard.paymentservice.entity.PaymentSettlement;

import java.time.LocalDateTime;

public record PaymentSettlementResponse(

        String id,
        String paymentId,
        String transactionId,
        String reservationId,
        String status,
        String processingOutcome,
        String processorReference,
        String failureReason,
        LocalDateTime lastAttemptAt,
        LocalDateTime completedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static PaymentSettlementResponse from(
            PaymentSettlement settlement
    ) {

        return new PaymentSettlementResponse(
                settlement.getId(),
                settlement.getPaymentId(),
                settlement.getTransactionId(),
                settlement.getReservationId(),
                settlement.getStatus(),
                settlement.getProcessingOutcome(),
                settlement.getProcessorReference(),
                settlement.getFailureReason(),
                settlement.getLastAttemptAt(),
                settlement.getCompletedAt(),
                settlement.getCreatedAt(),
                settlement.getUpdatedAt()
        );
    }
}