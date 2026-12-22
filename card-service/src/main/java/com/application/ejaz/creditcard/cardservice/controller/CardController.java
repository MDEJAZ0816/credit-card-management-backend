package com.application.ejaz.creditcard.cardservice.controller;

import com.application.ejaz.creditcard.cardservice.dto.CardRequest;
import com.application.ejaz.creditcard.cardservice.dto.CardResponse;
import com.application.ejaz.creditcard.cardservice.dto.CommandResponse;
import com.application.ejaz.creditcard.cardservice.service.CardService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cards")
public class CardController {
    private final CardService cards;

    public CardController(CardService cards) {
        this.cards = cards;
    }

    @GetMapping
    public Page<CardResponse> list(Authentication authentication,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        return cards.list(authentication.getName(), page, size);
    }

    @GetMapping("/{id}")
    public CardResponse get(Authentication authentication, @PathVariable String id) {
        return cards.get(authentication.getName(), id);
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public CommandResponse request(Authentication authentication, @RequestHeader("Idempotency-Key") String key,
                                   @Valid @RequestBody CardRequest request) {
        return cards.issue(authentication.getName(), key, request.type());
    }

    @PostMapping("/{id}/activate")
    public CommandResponse activate(Authentication authentication, @PathVariable String id,
                                    @RequestHeader("Idempotency-Key") String key) {
        return cards.activate(authentication.getName(), id, key);
    }

    @PostMapping("/{id}/freeze")
    public CommandResponse freeze(Authentication authentication, @PathVariable String id,
                                  @RequestHeader("Idempotency-Key") String key) {
        return cards.freeze(authentication.getName(), id, key);
    }
}
