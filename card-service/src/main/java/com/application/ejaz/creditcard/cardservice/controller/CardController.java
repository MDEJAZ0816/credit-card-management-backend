package com.application.ejaz.creditcard.cardservice.controller;

import com.application.ejaz.creditcard.cardservice.DTO.CardRequest;
import com.application.ejaz.creditcard.cardservice.DTO.CardResponse;
import com.application.ejaz.creditcard.cardservice.service.CardService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cards")
public class CardController {

    private final CardService cardService;

    public CardController(CardService cardService) {
        this.cardService = cardService;
    }

    // 1. Request a new credit card
    @PostMapping("/requests")
    public ResponseEntity<CardResponse> requestCard(
            Authentication authentication,
            @Valid @RequestBody CardRequest request
    ) {
        CardResponse response = cardService.requestCard(
                authentication.getName(),
                request
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // 2. Get all cards belonging to the logged-in customer
    @GetMapping
    public ResponseEntity<List<CardResponse>> getMyCards(
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                cardService.getMyCards(authentication.getName())
        );
    }

    // 3. Get a specific card
    @GetMapping("/{cardId}")
    public ResponseEntity<CardResponse> getCardById(
            Authentication authentication,
            @PathVariable String cardId
    ) {
        return ResponseEntity.ok(
                cardService.getCardById(authentication.getName(), cardId)
        );
    }

    // 4. Simulate card issuance
    // Local development only. Do not expose as a customer operation in production.
    @PostMapping("/{cardId}/issue")
    public ResponseEntity<CardResponse> issueCard(
            Authentication authentication,
            @PathVariable String cardId
    ) {
        return ResponseEntity.ok(
                cardService.issueCard(authentication.getName(), cardId)
        );
    }

    // 5. Activate an issued card
    @PostMapping("/{cardId}/activate")
    public ResponseEntity<CardResponse> activateCard(
            Authentication authentication,
            @PathVariable String cardId
    ) {
        return ResponseEntity.ok(
                cardService.activateCard(authentication.getName(), cardId)
        );
    }

    // 6. Freeze an active card
    @PostMapping("/{cardId}/freeze")
    public ResponseEntity<CardResponse> freezeCard(
            Authentication authentication,
            @PathVariable String cardId
    ) {
        return ResponseEntity.ok(
                cardService.freezeCard(authentication.getName(), cardId)
        );
    }

    // 7. Unfreeze a blocked card
    @PostMapping("/{cardId}/unfreeze")
    public ResponseEntity<CardResponse> unfreezeCard(
            Authentication authentication,
            @PathVariable String cardId
    ) {
        return ResponseEntity.ok(
                cardService.unfreezeCard(authentication.getName(), cardId)
        );
    }
}