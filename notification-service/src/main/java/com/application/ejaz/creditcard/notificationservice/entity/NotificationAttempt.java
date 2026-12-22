package com.application.ejaz.creditcard.notificationservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import java.time.Instant;
import java.util.UUID;

@Entity
@Immutable
@Table(name = "notification_attempts", uniqueConstraints = @UniqueConstraint(columnNames = {"notification_id", "attempt_number"}))
@Getter @NoArgsConstructor
public class NotificationAttempt {
    @Id @Column(length = 36) private String id;
    @Column(name = "notification_id", nullable = false, length = 36) private String notificationId;
    @Column(name = "attempt_number", nullable = false) private int attemptNumber;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private AttemptOutcome outcome;
    @Column(name = "simulated_reference", length = 48) private String simulatedReference;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;
    @Version private Long version;

    public NotificationAttempt(String notificationId, int number, AttemptOutcome outcome, Instant now) {
        id = UUID.randomUUID().toString();
        this.notificationId = notificationId;
        attemptNumber = number;
        this.outcome = outcome;
        simulatedReference = outcome == AttemptOutcome.SUCCESS ? "SIM-" + id : null;
        occurredAt = now;
    }
}
