package com.application.ejaz.creditcard.rewardsservice.service;

import com.application.ejaz.creditcard.rewardsservice.dto.AccrualBalance;
import com.application.ejaz.creditcard.rewardsservice.dto.RewardDtos.*;
import com.application.ejaz.creditcard.rewardsservice.entity.*;
import com.application.ejaz.creditcard.rewardsservice.repository.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Profile("local")
public class RewardSimulationService {
    private final RewardAccountRepository accounts;
    private final RewardEntryRepository entries;
    private final RewardAllocationRepository allocations;
    private final RewardCommandRepository commands;
    private final SyntheticSourceClient source;

    public RewardSimulationService(RewardAccountRepository accounts, RewardEntryRepository entries,
            RewardAllocationRepository allocations, RewardCommandRepository commands, SyntheticSourceClient source) {
        this.accounts = accounts;
        this.entries = entries;
        this.allocations = allocations;
        this.commands = commands;
        this.source = source;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommandResponse initialize(String owner, String key, UUID cardId, String authorization) {
        String fingerprint = cardId.toString();
        Optional<CommandResponse> replay = replay(owner, key, "INITIALIZE", fingerprint);
        if (replay.isPresent()) return replay.get();
        source.requireActiveCard(fingerprint, authorization);
        if (accounts.findByCardIdAndOwner(fingerprint, owner).isPresent()) throw conflict("Account already exists");
        RewardAccount account = accounts.save(new RewardAccount(owner, fingerprint));
        return remember(owner, key, "INITIALIZE", fingerprint, account.getId(), "CREATED");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommandResponse accrue(String owner, String key, AccrualRequest request, String authorization) {
        String card = request.cardId().toString();
        String transaction = request.transactionId().toString();
        String fingerprint = card + ":" + transaction;
        Optional<CommandResponse> replay = replay(owner, key, "ACCRUE", fingerprint);
        if (replay.isPresent()) return replay.get();
        long points = source.pointsFor(card, transaction, authorization);
        RewardAccount account = lockOwned(owner, request.cardId());
        replay = replay(owner, key, "ACCRUE", fingerprint);
        if (replay.isPresent()) return replay.get();
        if (entries.existsByTransactionIdAndType(transaction, EntryType.ACCRUAL)) {
            throw conflict("Transaction already accrued");
        }
        RewardEntry entry = entries.save(RewardEntry.accrual(account.getId(), transaction, points, Instant.now()));
        return remember(owner, key, "ACCRUE", fingerprint, entry.getId(), "ACCRUED");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommandResponse redeem(String owner, String key, RedemptionRequest request) {
        String fingerprint = request.cardId() + ":" + request.item().name();
        Optional<CommandResponse> replay = replay(owner, key, "REDEEM", fingerprint);
        if (replay.isPresent()) return replay.get();
        RewardAccount account = lockOwned(owner, request.cardId());
        replay = replay(owner, key, "REDEEM", fingerprint);
        if (replay.isPresent()) return replay.get();
        Instant now = Instant.now();
        List<AccrualBalance> balances = entries.balances(account.getId(), EntryType.ACCRUAL);
        long available = 0;
        for (AccrualBalance balance : balances) {
            long remaining = RewardService.remaining(balance);
            if (balance.expiresAt().isAfter(now)) available = Math.addExact(available, remaining);
        }
        long cost = request.item().cost();
        if (available < cost) throw conflict("Insufficient unexpired simulated points");
        RewardEntry debit = entries.save(RewardEntry.redemption(account.getId(), request.item().name(), cost, now));
        long needed = cost;
        for (AccrualBalance balance : balances) {
            if (!balance.expiresAt().isAfter(now) || needed == 0) continue;
            long used = Math.min(needed, RewardService.remaining(balance));
            if (used > 0) {
                allocations.save(new RewardAllocation(debit.getId(), balance.id(), used));
                needed -= used;
            }
        }
        if (needed != 0) throw new IllegalStateException("Rewards allocation failed");
        return remember(owner, key, "REDEEM", fingerprint, debit.getId(), "REDEEMED");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommandResponse reverse(String owner, String key, UUID cardId, UUID accrualId) {
        String fingerprint = cardId + ":" + accrualId;
        Optional<CommandResponse> replay = replay(owner, key, "REVERSE", fingerprint);
        if (replay.isPresent()) return replay.get();
        RewardAccount account = lockOwned(owner, cardId);
        replay = replay(owner, key, "REVERSE", fingerprint);
        if (replay.isPresent()) return replay.get();
        RewardEntry original = entries.findByIdAndAccountId(accrualId.toString(), account.getId())
                .filter(entry -> entry.getType() == EntryType.ACCRUAL)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Accrual not found"));
        AccrualBalance balance = entries.balances(account.getId(), EntryType.ACCRUAL).stream()
                .filter(b -> b.id().equals(original.getId())).findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing accrual balance"));
        Instant now = Instant.now();
        if (!balance.expiresAt().isAfter(now) || RewardService.remaining(balance) != balance.points()) {
            throw conflict("Only unspent, unexpired accruals can be reversed in the simulation");
        }
        RewardEntry debit = entries.save(RewardEntry.debit(account.getId(), EntryType.REVERSAL, original.getId(), balance.points(), now));
        allocations.save(new RewardAllocation(debit.getId(), original.getId(), balance.points()));
        return remember(owner, key, "REVERSE", fingerprint, debit.getId(), "REVERSED");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommandResponse expire(String owner, String key, UUID cardId) {
        String fingerprint = cardId.toString();
        Optional<CommandResponse> replay = replay(owner, key, "EXPIRE", fingerprint);
        if (replay.isPresent()) return replay.get();
        RewardAccount account = lockOwned(owner, cardId);
        replay = replay(owner, key, "EXPIRE", fingerprint);
        if (replay.isPresent()) return replay.get();
        Instant now = Instant.now();
        for (AccrualBalance balance : entries.balances(account.getId(), EntryType.ACCRUAL)) {
            long remaining = RewardService.remaining(balance);
            if (!balance.expiresAt().isAfter(now) && remaining > 0) {
                RewardEntry debit = entries.save(RewardEntry.debit(account.getId(), EntryType.EXPIRY, balance.id(), remaining, now));
                allocations.save(new RewardAllocation(debit.getId(), balance.id(), remaining));
            }
        }
        return remember(owner, key, "EXPIRE", fingerprint, account.getId(), "PROCESSED");
    }

    private RewardAccount lockOwned(String owner, UUID cardId) {
        return accounts.lockOwned(cardId.toString(), owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rewards account not found"));
    }

    private Optional<CommandResponse> replay(String owner, String key, String operation, String fingerprint) {
        if (key == null || !key.matches("[A-Za-z0-9._:-]{1,128}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid idempotency key");
        }
        return commands.findByOwnerAndRequestKey(owner, key).map(command -> {
            if (!operation.equals(command.getOperation()) || !fingerprint.equals(command.getFingerprint())) {
                throw conflict("Idempotency key was already used for a different command");
            }
            return new CommandResponse(command.getResultId(), command.getResultStatus(), true);
        });
    }

    private CommandResponse remember(String owner, String key, String operation, String fingerprint, String id, String status) {
        commands.save(new RewardCommand(owner, key, operation, fingerprint, id, status));
        return new CommandResponse(id, status, true);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
