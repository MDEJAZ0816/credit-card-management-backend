package com.application.ejaz.creditcard.cardservice.service;

import com.application.ejaz.creditcard.cardservice.DTO.CardRequest;
import com.application.ejaz.creditcard.cardservice.DTO.CardResponse;
import com.application.ejaz.creditcard.cardservice.entity.Card;
import com.application.ejaz.creditcard.cardservice.repository.CardRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CardService {

    private final CardRepository cardRepository;

    public CardService(CardRepository cardRepository) {
        this.cardRepository = cardRepository;
    }

    // 1. Customer requests a new credit card
    @Transactional
    public CardResponse requestCard(
            String customerEmail,
            CardRequest request
    ) {

        Card card = new Card();

        card.setCustomerEmail(customerEmail);
        card.setCardType(request.cardType());
        card.setStatus("REQUESTED");
        card.setActive(false);
        card.setMaskedCardNumber(null);

        Card savedCard = cardRepository.saveAndFlush(card);

        return CardResponse.from(savedCard);
    }

    // 2. Customer retrieves their own cards
    @Transactional(readOnly = true)
    public List<CardResponse> getMyCards(String customerEmail) {

        return cardRepository.findByCustomerEmail(customerEmail)
                .stream()
                .map(CardResponse::from)
                .toList();
    }

    // 3. Customer retrieves a specific owned card
    @Transactional(readOnly = true)
    public CardResponse getCardById(
            String customerEmail,
            String cardId
    ) {

        Card card = findOwnedCard(customerEmail, cardId);

        return CardResponse.from(card);
    }

    // 4. ADMIN ONLY: Issue a requested credit card
    @Transactional
    public CardResponse issueCard(
            String adminEmail,
            String cardId
    ) {

        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Card request not found"
                ));

        if (!"REQUESTED".equals(card.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only requested cards can be issued"
            );
        }

        // Local demonstration: masked card details only
        card.setMaskedCardNumber("**** **** **** 4821");
        card.setStatus("ISSUED");
        card.setActive(false);

        Card savedCard = cardRepository.saveAndFlush(card);

        // Admin identity will be used for audit records later.
        // Never replace the customer's email with adminEmail.

        return CardResponse.from(savedCard);
    }

    // 5. Customer activates their issued card
    @Transactional
    public CardResponse activateCard(
            String customerEmail,
            String cardId
    ) {

        Card card = findOwnedCard(customerEmail, cardId);

        if (!"ISSUED".equals(card.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only issued cards can be activated"
            );
        }

        card.setStatus("ACTIVE");
        card.setActive(true);

        return CardResponse.from(cardRepository.saveAndFlush(card));
    }

    // 6. Customer freezes their active card
    @Transactional
    public CardResponse freezeCard(
            String customerEmail,
            String cardId
    ) {

        Card card = findOwnedCard(customerEmail, cardId);

        if (!"ACTIVE".equals(card.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only active cards can be frozen"
            );
        }

        card.setStatus("BLOCKED");
        card.setActive(false);

        return CardResponse.from(cardRepository.saveAndFlush(card));
    }

    // 7. Customer unfreezes their blocked card
    @Transactional
    public CardResponse unfreezeCard(
            String customerEmail,
            String cardId
    ) {

        Card card = findOwnedCard(customerEmail, cardId);

        if (!"BLOCKED".equals(card.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only blocked cards can be unfrozen"
            );
        }

        card.setStatus("ACTIVE");
        card.setActive(true);

        return CardResponse.from(cardRepository.saveAndFlush(card));
    }

    // Customer ownership verification
    private Card findOwnedCard(
            String customerEmail,
            String cardId
    ) {

        return cardRepository
                .findByIdAndCustomerEmail(cardId, customerEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Card not found"
                ));
    }
}