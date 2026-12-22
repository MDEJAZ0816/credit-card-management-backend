package com.application.ejaz.creditcard.cardservice.service;

import com.application.ejaz.creditcard.cardservice.dto.CommandResponse;
import com.application.ejaz.creditcard.cardservice.entity.*;
import com.application.ejaz.creditcard.cardservice.integration.CardProcessor;
import com.application.ejaz.creditcard.cardservice.repository.CardCommandRepository;
import com.application.ejaz.creditcard.cardservice.repository.CardLifecycleEventRepository;
import com.application.ejaz.creditcard.cardservice.repository.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CardServiceTest {
    private final CardRepository cards = mock(CardRepository.class);
    private final CardCommandRepository commands = mock(CardCommandRepository.class);
    private final CardLifecycleEventRepository events = mock(CardLifecycleEventRepository.class);
    private final CardProcessor processor = mock(CardProcessor.class);
    private final CardService service = new CardService(cards, commands, events, processor);
    private Card card;

    @BeforeEach
    void setUp() {
        card = Card.issued("owner@example.test", CardType.VIRTUAL, "sim-reference", "0000");
    }

    @Test
    void issuanceReplayReturnsOriginalResultWithoutCallingProcessor() {
        CardCommand original = new CardCommand(card.getOwner(), "key", "ISSUE", "VIRTUAL", card);
        when(commands.findByOwnerAndRequestKey(card.getOwner(), "key")).thenReturn(Optional.of(original));
        CommandResponse response = service.issue(card.getOwner(), "key", CardType.VIRTUAL);
        assertEquals(card.getId(), response.cardId());
        assertEquals(CardStatus.ISSUED, response.status());
        verifyNoInteractions(processor);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> service.issue(card.getOwner(), "key", CardType.PHYSICAL)).getStatusCode());
    }

    @Test
    void activationAndFreezeRequireExpectedStateAndProcessorConfirmation() {
        when(cards.findOwnedForUpdate(card.getId(), card.getOwner())).thenReturn(Optional.of(card));
        service.activate(card.getOwner(), card.getId(), "activate-key");
        assertEquals(CardStatus.ACTIVE, card.getStatus());
        verify(processor).activate("sim-reference");
        service.freeze(card.getOwner(), card.getId(), "freeze-key");
        assertEquals(CardStatus.BLOCKED, card.getStatus());
        verify(processor).freeze("sim-reference");
        verify(events, times(2)).save(any(CardLifecycleEvent.class));
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> service.activate(card.getOwner(), card.getId(), "new-key")).getStatusCode());
    }

    @Test
    void failedProcessorDoesNotChangeCardOrRecordEvent() {
        when(cards.findOwnedForUpdate(card.getId(), card.getOwner())).thenReturn(Optional.of(card));
        doThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE))
                .when(processor).activate("sim-reference");
        assertThrows(ResponseStatusException.class, () -> service.activate(card.getOwner(), card.getId(), "key"));
        assertEquals(CardStatus.ISSUED, card.getStatus());
        verifyNoInteractions(events);
        verify(commands, never()).saveAndFlush(any());
    }

    @Test
    void otherCustomerCannotOperateOnCard() {
        when(cards.findOwnedForUpdate(card.getId(), "other@example.test")).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> service.activate("other@example.test", card.getId(), "key")).getStatusCode());
        verifyNoInteractions(processor);
    }
}
