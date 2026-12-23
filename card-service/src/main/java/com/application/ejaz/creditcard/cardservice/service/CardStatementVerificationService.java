package com.application.ejaz.creditcard.cardservice.service;

import com.application.ejaz.creditcard.cardservice.DTO.CardStatementVerificationResponse;
import com.application.ejaz.creditcard.cardservice.entity.Card;
import com.application.ejaz.creditcard.cardservice.repository.CardRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CardStatementVerificationService {

    private final CardRepository cardRepository;

    public CardStatementVerificationService(
            CardRepository cardRepository
    ) {
        this.cardRepository = cardRepository;
    }

    // Retrieve card details for an authorized Statement Service request.
    // Does not modify card status or credit limits.
    @Transactional(readOnly = true)
    public CardStatementVerificationResponse verifyCardForStatement(
            String cardId
    ) {

        if (cardId == null || cardId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Card ID is required"
            );
        }

        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Card not found"
                ));

        if (card.getCustomerEmail() == null
                || card.getCustomerEmail().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Card ownership information is missing"
            );
        }

        return CardStatementVerificationResponse.from(card);
    }
}