package com.application.ejaz.creditcard.cardservice.service;

import com.application.ejaz.creditcard.cardservice.dto.CardResponse;
import com.application.ejaz.creditcard.cardservice.dto.CommandResponse;
import com.application.ejaz.creditcard.cardservice.entity.*;
import com.application.ejaz.creditcard.cardservice.integration.CardProcessor;
import com.application.ejaz.creditcard.cardservice.repository.CardCommandRepository;
import com.application.ejaz.creditcard.cardservice.repository.CardLifecycleEventRepository;
import com.application.ejaz.creditcard.cardservice.repository.CardRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
public class CardService {
    private final CardRepository cards;
    private final CardCommandRepository commands;
    private final CardLifecycleEventRepository events;
    private final CardProcessor processor;

    public CardService(CardRepository cards, CardCommandRepository commands,
                       CardLifecycleEventRepository events, CardProcessor processor) {
        this.cards = cards;
        this.commands = commands;
        this.events = events;
        this.processor = processor;
    }

    @Transactional(readOnly = true)
    public Page<CardResponse> list(String owner, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        }
        return cards.findByOwner(owner, PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")))).map(CardResponse::from);
    }

    @Transactional(readOnly = true)
    public CardResponse get(String owner, String id) {
        return CardResponse.from(cards.findByIdAndOwner(id, owner).orElseThrow(CardService::notFound));
    }

    @Transactional
    public CommandResponse issue(String owner, String key, CardType type) {
        validateKey(key);
        CardCommand existing = commands.findByOwnerAndRequestKey(owner, key).orElse(null);
        if (existing != null) return replay(existing, "ISSUE", type.name());

        CardProcessor.IssuedCard issued = processor.issue(type);
        Card card = Card.issued(owner, type, issued.reference(), issued.lastFour());
        cards.save(card);
        events.save(new CardLifecycleEvent(card, null));
        commands.saveAndFlush(new CardCommand(owner, key, "ISSUE", type.name(), card));
        return new CommandResponse(card.getId(), card.getStatus());
    }

    @Transactional
    public CommandResponse activate(String owner, String id, String key) {
        return changeStatus(owner, id, key, "ACTIVATE", CardStatus.ISSUED, CardStatus.ACTIVE);
    }

    @Transactional
    public CommandResponse freeze(String owner, String id, String key) {
        return changeStatus(owner, id, key, "FREEZE", CardStatus.ACTIVE, CardStatus.BLOCKED);
    }

    private CommandResponse changeStatus(String owner, String id, String key, String operation,
                                         CardStatus expected, CardStatus target) {
        validateKey(key);
        CardCommand existing = commands.findByOwnerAndRequestKey(owner, key).orElse(null);
        if (existing != null) return replay(existing, operation, id);

        Card card = cards.findOwnedForUpdate(id, owner).orElseThrow(CardService::notFound);
        // Check again after taking the lock, so concurrent retries of the same card can replay.
        existing = commands.findByOwnerAndRequestKey(owner, key).orElse(null);
        if (existing != null) return replay(existing, operation, id);
        if (card.getStatus() != expected) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Card is not eligible for this action");
        }
        if (target == CardStatus.ACTIVE) processor.activate(card.getProcessorReference());
        else processor.freeze(card.getProcessorReference());
        card.setStatus(target);
        card.setUpdatedAt(Instant.now());
        events.save(new CardLifecycleEvent(card, expected));
        commands.saveAndFlush(new CardCommand(owner, key, operation, id, card));
        return new CommandResponse(card.getId(), target);
    }

    private static CommandResponse replay(CardCommand command, String operation, String value) {
        if (!command.getOperation().equals(operation) || !command.getRequestValue().equals(value)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key already used for a different request");
        }
        return new CommandResponse(command.getCardId(), command.getResultStatus());
    }

    private static void validateKey(String key) {
        if (key == null || !key.matches("[A-Za-z0-9._:-]{1,128}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid idempotency key");
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found");
    }
}
