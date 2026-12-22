package com.application.ejaz.creditcard.notificationservice.dto;

import com.application.ejaz.creditcard.notificationservice.entity.*;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public final class NotificationDtos {
    private NotificationDtos() { }

    public record PreferenceRequest(@NotNull Boolean emailEnabled, @NotNull Boolean smsEnabled) { }
    public record CreateRequest(@NotNull UUID eventId, @NotNull NotificationTemplate template, @NotNull Channel channel) { }
    public enum SimulatedOutcome { SUCCESS, RETRYABLE_FAILURE, PERMANENT_FAILURE }
    public record AttemptRequest(@NotNull SimulatedOutcome outcome) { }
    public record CommandResponse(String id, String status, boolean simulated) { }
    public record PreferenceResponse(boolean inAppEnabled, boolean emailEnabled, boolean smsEnabled,
                                     Instant updatedAt, boolean simulated) { }
    public record NotificationResponse(String id, String eventId, NotificationTemplate template, String templateVersion,
            String message, Channel channel, NotificationStatus status, int attemptCount, Instant nextAttemptAt,
            Instant readAt, Instant createdAt, Instant updatedAt, boolean simulated) {
        public static NotificationResponse from(Notification n) {
            return new NotificationResponse(n.getId(), n.getEventId(), n.getTemplate(), n.getTemplateVersion(),
                    n.getMessage(), n.getChannel(), n.getStatus(), n.getAttemptCount(), n.getNextAttemptAt(),
                    n.getReadAt(), n.getCreatedAt(), n.getUpdatedAt(), true);
        }
    }
    public record AttemptResponse(String id, int attemptNumber, AttemptOutcome outcome,
                                  String simulatedReference, Instant occurredAt, boolean simulated) {
        public static AttemptResponse from(NotificationAttempt attempt) {
            return new AttemptResponse(attempt.getId(), attempt.getAttemptNumber(), attempt.getOutcome(),
                    attempt.getSimulatedReference(), attempt.getOccurredAt(), true);
        }
    }
}
