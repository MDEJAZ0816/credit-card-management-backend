package com.application.ejaz.creditcard.cardservice.dto;

import com.application.ejaz.creditcard.cardservice.entity.Card;
import com.application.ejaz.creditcard.cardservice.entity.CardStatus;
import com.application.ejaz.creditcard.cardservice.entity.CardType;
import java.time.Instant;

public record CardResponse(String id, CardType type, CardStatus status, String maskedPan,
                           Instant createdAt, Instant updatedAt) {
    public static CardResponse from(Card card) {
        return new CardResponse(card.getId(), card.getCardType(), card.getStatus(),
                "**** " + card.getLastFour(), card.getCreatedAt(), card.getUpdatedAt());
    }
}
