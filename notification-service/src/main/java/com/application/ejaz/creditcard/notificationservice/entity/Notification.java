package com.application.ejaz.creditcard.notificationservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications", uniqueConstraints = @UniqueConstraint(columnNames = {"owner", "event_id", "channel"}))
@Getter @NoArgsConstructor
public class Notification {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false, length = 255) private String owner;
    @Column(name = "event_id", nullable = false, length = 36) private String eventId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private NotificationTemplate template;
    @Column(name = "template_version", nullable = false, length = 32) private String templateVersion;
    @Column(nullable = false, length = 256) private String message;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private Channel channel;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private NotificationStatus status;
    @Column(name = "attempt_count", nullable = false) private int attemptCount;
    @Column(name = "next_attempt_at") private Instant nextAttemptAt;
    @Column(name = "read_at") private Instant readAt;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Version private Long version;

    public Notification(String owner, String eventId, NotificationTemplate template, Channel channel,
                        boolean allowed, Instant now) {
        id = UUID.randomUUID().toString();
        this.owner = owner;
        this.eventId = eventId;
        this.template = template;
        templateVersion = template.version();
        message = template.message();
        this.channel = channel;
        status = allowed ? NotificationStatus.PENDING : NotificationStatus.SUPPRESSED;
        createdAt = now;
        updatedAt = now;
    }

    public boolean canAttempt(Instant now) {
        return status == NotificationStatus.PENDING
                || (status == NotificationStatus.RETRY_PENDING && !nextAttemptAt.isAfter(now));
    }

    public void applyAttempt(AttemptOutcome outcome, Instant now) {
        if (!canAttempt(now)) throw new IllegalStateException("Notification cannot be attempted");
        attemptCount++;
        nextAttemptAt = null;
        status = switch (outcome) {
            case SUCCESS -> NotificationStatus.SIMULATED_DELIVERED;
            case PERMANENT_FAILURE -> NotificationStatus.DEAD_LETTER;
            case SUPPRESSED_BY_PREFERENCE -> NotificationStatus.SUPPRESSED;
            case RETRYABLE_FAILURE -> {
                if (attemptCount >= 3) yield NotificationStatus.DEAD_LETTER;
                nextAttemptAt = now.plusSeconds(attemptCount == 1 ? 30 : 60);
                yield NotificationStatus.RETRY_PENDING;
            }
        };
        updatedAt = now;
    }

    public void markRead(Instant now) {
        if (channel != Channel.IN_APP || status != NotificationStatus.SIMULATED_DELIVERED) {
            throw new IllegalStateException("Only delivered in-app notifications can be marked read");
        }
        if (readAt == null) {
            readAt = now;
            updatedAt = now;
        }
    }
}
