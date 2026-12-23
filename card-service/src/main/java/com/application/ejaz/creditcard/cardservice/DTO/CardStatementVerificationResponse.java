package com.application.ejaz.creditcard.cardservice.DTO;

import com.application.ejaz.creditcard.cardservice.entity.Card;

public record CardStatementVerificationResponse(

        String cardId,
        String customerEmail,
        String cardType,
        String status,
        String maskedCardNumber,
        boolean active

) {

    public static CardStatementVerificationResponse from(Card card) {

        return new CardStatementVerificationResponse(
                card.getId(),
                card.getCustomerEmail(),
                card.getCardType(),
                card.getStatus(),
                card.getMaskedCardNumber(),
                card.isActive()
        );
    }
}