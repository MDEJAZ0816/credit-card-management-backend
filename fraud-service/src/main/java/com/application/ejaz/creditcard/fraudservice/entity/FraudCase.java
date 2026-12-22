package com.application.ejaz.creditcard.fraudservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fraud_cases", uniqueConstraints = @UniqueConstraint(columnNames = "alert_id"))
@Getter @NoArgsConstructor
public class FraudCase {
    @Id @Column(length = 36) private String id;
    @Column(name = "alert_id", nullable = false, length = 36) private String alertId;
    @Column(nullable = false, length = 255) private String owner;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private CaseStatus status;
    @Enumerated(EnumType.STRING) @Column(length = 32) private CaseStatus disposition;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Version private Long version;

    public FraudCase(String alertId, String owner, Instant now) {
        id = UUID.randomUUID().toString();
        this.alertId = alertId;
        this.owner = owner;
        status = CaseStatus.NEW;
        createdAt = now;
        updatedAt = now;
    }

    public boolean canTransition(CaseStatus next) {
        return (status == CaseStatus.NEW && next == CaseStatus.INVESTIGATING)
                || (status == CaseStatus.INVESTIGATING && (next == CaseStatus.CONFIRMED || next == CaseStatus.NOT_FRAUD))
                || ((status == CaseStatus.CONFIRMED || status == CaseStatus.NOT_FRAUD) && next == CaseStatus.CLOSED);
    }

    public void transition(CaseStatus next, Instant now) {
        if (!canTransition(next)) throw new IllegalStateException("Invalid case transition");
        if (next == CaseStatus.CONFIRMED || next == CaseStatus.NOT_FRAUD) disposition = next;
        status = next;
        updatedAt = now;
    }
}
