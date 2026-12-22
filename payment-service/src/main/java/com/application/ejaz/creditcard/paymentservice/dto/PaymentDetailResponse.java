package com.application.ejaz.creditcard.paymentservice.dto;

import com.application.ejaz.creditcard.paymentservice.entity.PaymentHistory;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentStatus;
import java.time.Instant;
import java.util.List;

public record PaymentDetailResponse(PaymentResponse payment, List<StatusEvent> history) {
    public record StatusEvent(PaymentStatus status, Instant occurredAt) {
        public static StatusEvent from(PaymentHistory history) {
            return new StatusEvent(history.getStatus(), history.getOccurredAt());
        }
    }
}
