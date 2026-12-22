package com.application.ejaz.creditcard.transactionservice.dto;

import com.application.ejaz.creditcard.transactionservice.entity.TransactionHistory;
import com.application.ejaz.creditcard.transactionservice.entity.TransactionStatus;
import java.time.Instant;
import java.util.List;

public record TransactionDetailResponse(TransactionResponse transaction, List<StatusEvent> history) {
    public record StatusEvent(TransactionStatus status, Instant occurredAt) {
        public static StatusEvent from(TransactionHistory history) {
            return new StatusEvent(history.getStatus(), history.getOccurredAt());
        }
    }
}
