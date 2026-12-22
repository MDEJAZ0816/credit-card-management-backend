package com.application.ejaz.creditcard.fraudservice.dto;

import com.application.ejaz.creditcard.fraudservice.entity.*;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public final class FraudDtos {
    private FraudDtos() { }

    public record CreateAlertRequest(@NotNull UUID transactionId) { }
    public enum CustomerResponse { RECOGNIZED, NOT_RECOGNIZED }
    public record RespondRequest(@NotNull CustomerResponse response) { }
    public record CaseTransitionRequest(@NotNull CaseStatus status) { }
    public record CommandResponse(String id, String status, boolean simulated) { }
    public record AlertResponse(String id, String cardId, String transactionId, AlertStatus status,
                                Instant createdAt, Instant updatedAt, boolean simulated) {
        public static AlertResponse from(FraudAlert alert) {
            return new AlertResponse(alert.getId(), alert.getCardId(), alert.getTransactionId(),
                    alert.getStatus(), alert.getCreatedAt(), alert.getUpdatedAt(), true);
        }
    }
    public record CaseResponse(String id, CaseStatus status, CaseStatus disposition, String priority,
                               String protectiveAction, Instant createdAt, Instant updatedAt, boolean simulated) {
        public static CaseResponse from(FraudCase fraudCase) {
            return new CaseResponse(fraudCase.getId(), fraudCase.getStatus(), fraudCase.getDisposition(), "URGENT",
                    "NOT_PERFORMED", fraudCase.getCreatedAt(), fraudCase.getUpdatedAt(), true);
        }
    }
    public record AlertDetail(AlertResponse alert, CaseResponse fraudCase, boolean simulated) { }
    public record HistoryResponse(String id, String caseId, String eventType, String actorType,
                                  String channel, Instant occurredAt, boolean simulated) {
        public static HistoryResponse from(FraudHistory event) {
            return new HistoryResponse(event.getId(), event.getCaseId(), event.getEventType(), event.getActorType(),
                    event.getChannel(), event.getOccurredAt(), true);
        }
    }
}
