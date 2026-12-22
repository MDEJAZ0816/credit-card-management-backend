package com.application.ejaz.creditcard.rewardsservice.service;

import com.application.ejaz.creditcard.rewardsservice.dto.AccrualBalance;
import com.application.ejaz.creditcard.rewardsservice.dto.RewardDtos.*;
import com.application.ejaz.creditcard.rewardsservice.entity.*;
import com.application.ejaz.creditcard.rewardsservice.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RewardSimulationServiceTest {
    private final RewardAccountRepository accounts = mock(RewardAccountRepository.class);
    private final RewardEntryRepository entries = mock(RewardEntryRepository.class);
    private final RewardAllocationRepository allocations = mock(RewardAllocationRepository.class);
    private final RewardCommandRepository commands = mock(RewardCommandRepository.class);
    private final SyntheticSourceClient source = mock(SyntheticSourceClient.class);
    private final UUID card = UUID.randomUUID();
    private final RewardAccount account = new RewardAccount("owner@example.com", card.toString());
    private RewardSimulationService service;

    @BeforeEach
    void setUp() {
        service = new RewardSimulationService(accounts, entries, allocations, commands, source);
        when(accounts.lockOwned(card.toString(), "owner@example.com")).thenReturn(Optional.of(account));
        when(entries.save(any(RewardEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void redemptionSkipsExpiredPointsAndConsumesOldestUnexpiredFirst() {
        Instant now = Instant.now();
        when(entries.balances(account.getId(), EntryType.ACCRUAL)).thenReturn(List.of(
                new AccrualBalance("expired", 100, 0, now.minusSeconds(60), now.minusSeconds(200)),
                new AccrualBalance("first", 80, 20, now.plusSeconds(60), now.minusSeconds(100)),
                new AccrualBalance("second", 100, 0, now.plusSeconds(120), now)));

        service.redeem("owner@example.com", "redeem-1", new RedemptionRequest(card, CatalogueItem.SAMPLE_DONATION));

        ArgumentCaptor<RewardAllocation> captor = ArgumentCaptor.forClass(RewardAllocation.class);
        verify(allocations, times(2)).save(captor.capture());
        assertEquals(List.of("first", "second"), captor.getAllValues().stream().map(RewardAllocation::getAccrualEntryId).toList());
        assertEquals(List.of(60L, 40L), captor.getAllValues().stream().map(RewardAllocation::getPoints).toList());
    }

    @Test
    void redemptionRejectsWhenOnlyExpiredPointsRemain() {
        Instant now = Instant.now();
        when(entries.balances(account.getId(), EntryType.ACCRUAL))
                .thenReturn(List.of(new AccrualBalance("expired", 500, 0, now.minusSeconds(1), now.minusSeconds(200))));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.redeem("owner@example.com", "redeem-2", new RedemptionRequest(card, CatalogueItem.SAMPLE_DONATION)));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(entries, never()).save(any());
        verify(allocations, never()).save(any());
    }

    @Test
    void reversalRejectsAnAccrualAlreadyPartiallySpent() {
        RewardEntry original = RewardEntry.accrual(account.getId(), UUID.randomUUID().toString(), 100, Instant.now());
        when(entries.findByIdAndAccountId(original.getId(), account.getId())).thenReturn(Optional.of(original));
        when(entries.balances(account.getId(), EntryType.ACCRUAL)).thenReturn(List.of(
                new AccrualBalance(original.getId(), 100, 1, original.getExpiresAt(), original.getCreatedAt())));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.reverse("owner@example.com", "reverse-1", card, UUID.fromString(original.getId())));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(entries, never()).save(any());
    }

    @Test
    void replayReturnsOriginalResultWithoutCallingUpstream() {
        UUID tx = UUID.randomUUID();
        RewardCommand command = new RewardCommand("owner@example.com", "accrue-1", "ACCRUE",
                card + ":" + tx, "original-id", "ACCRUED");
        when(commands.findByOwnerAndRequestKey("owner@example.com", "accrue-1")).thenReturn(Optional.of(command));

        CommandResponse result = service.accrue("owner@example.com", "accrue-1", new AccrualRequest(card, tx), "Bearer token");

        assertEquals("original-id", result.id());
        verifyNoInteractions(source);
        verify(entries, never()).save(any());
    }

    @Test
    void reusingKeyForDifferentInputConflicts() {
        RewardCommand command = new RewardCommand("owner@example.com", "key", "EXPIRE", "another-card", "id", "PROCESSED");
        when(commands.findByOwnerAndRequestKey("owner@example.com", "key")).thenReturn(Optional.of(command));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.expire("owner@example.com", "key", card));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(accounts, never()).lockOwned(anyString(), anyString());
    }
}
