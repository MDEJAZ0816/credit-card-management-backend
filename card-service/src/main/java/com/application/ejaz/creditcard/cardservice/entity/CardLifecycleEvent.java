package com.application.ejaz.creditcard.cardservice.entity;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "card_lifecycle_events")
@NoArgsConstructor
public class CardLifecycleEvent {
    @Id @Column(length = 36)
    private String id;
    @Column(name = "card_id", nullable = false, length = 36)
    private String cardId;
    @Column(nullable = false, length = 255)
    private String actor;
    @Enumerated(EnumType.STRING) @Column(name = "previous_status", length = 32)
    private CardStatus previousStatus;
    @Enumerated(EnumType.STRING) @Column(name = "new_status", nullable = false, length = 32)
    private CardStatus newStatus;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    public CardLifecycleEvent(Card card, CardStatus previousStatus) {
        id = UUID.randomUUID().toString();
        cardId = card.getId();
        actor = card.getOwner();
        this.previousStatus = previousStatus;
        newStatus = card.getStatus();
        occurredAt = Instant.now();
    }
}
