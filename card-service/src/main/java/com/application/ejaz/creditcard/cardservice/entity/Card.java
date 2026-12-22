package com.application.ejaz.creditcard.cardservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cards")
@Getter @Setter @NoArgsConstructor
public class Card {
    @Id @Column(length = 36)
    private String id;
    @Column(nullable = false, length = 255)
    private String owner;
    @Enumerated(EnumType.STRING) @Column(name = "card_type", nullable = false, length = 16)
    private CardType cardType;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32)
    private CardStatus status;
    @Column(name = "processor_reference", nullable = false, length = 128)
    private String processorReference;
    @Column(name = "last_four", nullable = false, length = 4)
    private String lastFour;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @Version
    private long version;

    public static Card issued(String owner, CardType type, String reference, String lastFour) {
        Card card = new Card();
        card.id = UUID.randomUUID().toString();
        card.owner = owner;
        card.cardType = type;
        card.status = CardStatus.ISSUED;
        card.processorReference = reference;
        card.lastFour = lastFour;
        card.createdAt = Instant.now();
        card.updatedAt = card.createdAt;
        return card;
    }
}
