package com.application.ejaz.creditcard.transactionservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transaction_history")
@Getter @NoArgsConstructor
public class TransactionHistory {
    @Id @Column(length = 36) private String id;
    @Column(name = "transaction_id", nullable = false, length = 36) private String transactionId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private TransactionStatus status;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;

    public TransactionHistory(CardTransaction transaction) {
        id = UUID.randomUUID().toString();
        transactionId = transaction.getId();
        status = transaction.getStatus();
        occurredAt = Instant.now();
    }
}
