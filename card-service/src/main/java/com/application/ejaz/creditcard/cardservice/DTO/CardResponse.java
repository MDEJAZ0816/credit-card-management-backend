package com.application.ejaz.creditcard.cardservice.DTO;

import com.application.ejaz.creditcard.cardservice.entity.Card;

import java.time.LocalDateTime;

public record CardResponse(

        String id,
        String cardType,
        String status,
        String maskedCardNumber,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static CardResponse from(Card card) {

        return new CardResponse(
                card.getId(),
                card.getCardType(),
                card.getStatus(),
                card.getMaskedCardNumber(),
                card.isActive(),
                card.getCreatedAt(),
                card.getUpdatedAt()
        );
    }
}