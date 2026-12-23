package com.application.ejaz.creditcard.cardservice.controller;

import com.application.ejaz.creditcard.cardservice.DTO.CardStatementVerificationResponse;
import com.application.ejaz.creditcard.cardservice.service.CardStatementVerificationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/cards")
public class InternalCardStatementController {

    private final CardStatementVerificationService verificationService;

    public InternalCardStatementController(
            CardStatementVerificationService verificationService
    ) {
        this.verificationService = verificationService;
    }

    // Retrieve card details for authorized Statement Service requests.
    // Requires CARD_STATEMENT_READ service authorization.
    @GetMapping("/{cardId}/statement-verification")
    public ResponseEntity<CardStatementVerificationResponse> verifyCard(
            @PathVariable String cardId
    ) {

        CardStatementVerificationResponse response =
                verificationService.verifyCardForStatement(cardId);

        return ResponseEntity.ok(response);
    }
}