package com.application.ejaz.creditcard.fraudservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fraud_alerts", uniqueConstraints = @UniqueConstraint(columnNames = "transaction_id"))
@Getter @NoArgsConstructor
public class FraudAlert {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false, length = 255) private String owner;
    @Column(name = "card_id", nullable = false, length = 36) private String cardId;
    @Column(name = "transaction_id", nullable = false, length = 36) private String transactionId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private AlertStatus status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Version private Long version;

    public FraudAlert(String owner, String cardId, String transactionId, Instant now) {
        id = UUID.randomUUID().toString();
        this.owner = owner;
        this.cardId = cardId;
        this.transactionId = transactionId;
        status = AlertStatus.CUSTOMER_ACTION_PENDING;
        createdAt = now;
        updatedAt = now;
    }

    public void respond(AlertStatus response, Instant now) {
        if (status != AlertStatus.CUSTOMER_ACTION_PENDING
                || (response != AlertStatus.RECOGNIZED && response != AlertStatus.NOT_RECOGNIZED)) {
            throw new IllegalStateException("Invalid alert response");
        }
        status = response;
        updatedAt = now;
    }
}
