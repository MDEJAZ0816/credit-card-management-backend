package com.application.ejaz.creditcard.fraudservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import java.time.Instant;
import java.util.UUID;

@Entity
@Immutable
@Table(name = "fraud_history")
@Getter @NoArgsConstructor
public class FraudHistory {
    @Id @Column(length = 36) private String id;
    @Column(name = "alert_id", nullable = false, length = 36) private String alertId;
    @Column(name = "case_id", length = 36) private String caseId;
    @Column(name = "event_type", nullable = false, length = 48) private String eventType;
    @Column(name = "actor_type", nullable = false, length = 24) private String actorType;
    @Column(nullable = false, length = 24) private String channel;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;
    @Version private Long version;

    public FraudHistory(String alertId, String caseId, String eventType, String actorType, Instant now) {
        id = UUID.randomUUID().toString();
        this.alertId = alertId;
        this.caseId = caseId;
        this.eventType = eventType;
        this.actorType = actorType;
        channel = "SIMULATION_API";
        occurredAt = now;
    }
}
