package com.application.ejaz.creditcard.statementservice.service;

import com.application.ejaz.creditcard.statementservice.DTO.CardStatementVerificationResponse;
import com.application.ejaz.creditcard.statementservice.client.CardStatementVerificationClient;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StatementCardOwnershipService {

    private final CardStatementVerificationClient cardVerificationClient;

    public StatementCardOwnershipService(
            CardStatementVerificationClient cardVerificationClient
    ) {
        this.cardVerificationClient = cardVerificationClient;
    }

    /**
     * Verify that the requested card belongs to the
     * authenticated customer.
     *
     * customerEmail must come from a verified customer JWT.
     */
    public CardStatementVerificationResponse verifyOwnership(
            String cardId,
            String customerEmail
    ) {

        if (cardId == null || cardId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Card ID is required"
            );
        }

        if (customerEmail == null || customerEmail.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated customer identity is required"
            );
        }

        CardStatementVerificationResponse card =
                cardVerificationClient.verifyCard(cardId);

        if (!cardId.equals(card.cardId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Card verification returned an unexpected card ID"
            );
        }

        if (!customerEmail.equalsIgnoreCase(card.customerEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to access this card"
            );
        }

        return card;
    }
}