package com.application.ejaz.creditcard.cardservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "card_commands", uniqueConstraints = @UniqueConstraint(columnNames = {"owner", "request_key"}))
@Getter @NoArgsConstructor
public class CardCommand {
    @Id @Column(length = 36)
    private String id;
    @Column(nullable = false, length = 255)
    private String owner;
    @Column(name = "request_key", nullable = false, length = 128)
    private String requestKey;
    @Column(nullable = false, length = 16)
    private String operation;
    @Column(name = "request_value", nullable = false, length = 64)
    private String requestValue;
    @Column(name = "card_id", nullable = false, length = 36)
    private String cardId;
    @Enumerated(EnumType.STRING) @Column(name = "result_status", nullable = false, length = 32)
    private CardStatus resultStatus;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public CardCommand(String owner, String requestKey, String operation, String requestValue, Card card) {
        this.id = UUID.randomUUID().toString();
        this.owner = owner;
        this.requestKey = requestKey;
        this.operation = operation;
        this.requestValue = requestValue;
        this.cardId = card.getId();
        this.resultStatus = card.getStatus();
        this.createdAt = Instant.now();
    }
}
