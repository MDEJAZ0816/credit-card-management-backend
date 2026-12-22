package com.application.ejaz.creditcard.limitsservice.service;

import com.application.ejaz.creditcard.limitsservice.dto.CommandResponse;
import com.application.ejaz.creditcard.limitsservice.dto.CreateLimitRequest;
import com.application.ejaz.creditcard.limitsservice.dto.DecisionRequest;
import com.application.ejaz.creditcard.limitsservice.dto.InitializeLimitRequest;
import com.application.ejaz.creditcard.limitsservice.entity.*;
import com.application.ejaz.creditcard.limitsservice.repository.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@Profile("local")
public class SimulationService {
    private final LimitAccountRepository accounts;
    private final LimitRequestRepository requests;
    private final LimitHistoryRepository history;
    private final LimitCommandRepository commands;
    private final CardOwnershipClient cards;

    public SimulationService(LimitAccountRepository accounts, LimitRequestRepository requests,
                             LimitHistoryRepository history, LimitCommandRepository commands, CardOwnershipClient cards) {
        this.accounts = accounts;
        this.requests = requests;
        this.history = history;
        this.commands = commands;
        this.cards = cards;
    }

    @Transactional
    public CommandResponse initialize(String owner, String key, InitializeLimitRequest request, String authorization) {
        validateKey(key);
        String fingerprint = fingerprint(request.cardId(), money(request.creditLimit()), money(request.usedAmount()));
        var replay = replay(owner, key, "INITIALIZE", fingerprint);
        if (replay != null) return replay;
        if (request.usedAmount().compareTo(request.creditLimit()) > 0) throw badRequest("Used amount exceeds limit");
        cards.requireActiveCard(request.cardId().toString(), authorization);
        LimitAccount account = LimitAccount.create(owner, request.cardId().toString(), request.creditLimit(), request.usedAmount());
        accounts.saveAndFlush(account);
        history.save(LimitHistory.limit(account, owner, "INITIALIZED", null, null, account.getPermanentLimit(), null, now()));
        return saveCommand(owner, key, "INITIALIZE", fingerprint, account.getCardId(), "INITIALIZED");
    }

    @Transactional
    public CommandResponse create(String owner, String key, CreateLimitRequest request) {
        validateKey(key);
        String fingerprint = fingerprint(request.cardId(), money(request.requestedLimit()), request.type(),
                request.durationDays(), request.reason());
        var replay = replay(owner, key, "REQUEST", fingerprint);
        if (replay != null) return replay;
        if ((request.type() == RequestType.TEMPORARY && request.durationDays() == null)
                || (request.type() == RequestType.PERMANENT && request.durationDays() != null)) {
            throw badRequest("Duration is required only for temporary requests");
        }
        LimitAccount account = accounts.lockOwnedCard(request.cardId().toString(), owner).orElseThrow(LimitService::notFound);
        replay = replay(owner, key, "REQUEST", fingerprint);
        if (replay != null) return replay;
        Instant now = now();
        if (requests.lockByAccountAndStatus(account.getId(), RequestStatus.PENDING).isPresent()) {
            throw conflict("A request is already pending for this card");
        }
        if (request.requestedLimit().compareTo(account.getUsedAmount()) < 0
                || request.requestedLimit().compareTo(account.currentLimit(now)) == 0) {
            throw badRequest("Requested limit must differ from the current limit and cover simulated usage");
        }
        LimitRequest created = LimitRequest.create(account, request.requestedLimit(), request.type(),
                request.durationDays(), request.reason(), now);
        requests.saveAndFlush(created);
        history.save(LimitHistory.limit(account, owner, "REQUESTED", created.getId(), account.currentLimit(now), null, null, now));
        return saveCommand(owner, key, "REQUEST", fingerprint, created.getId(), "PENDING");
    }

    @Transactional
    public CommandResponse decide(String owner, String key, UUID requestId, DecisionRequest.Decision decision) {
        validateKey(key);
        String fingerprint = fingerprint(requestId, decision);
        var replay = replay(owner, key, "DECIDE", fingerprint);
        if (replay != null) return replay;
        String accountId = requests.findOwnedAccountId(requestId.toString(), owner).orElseThrow(LimitService::notFound);
        LimitAccount account = accounts.lockOwnedAccount(accountId, owner).orElseThrow(LimitService::notFound);
        LimitRequest request = requests.lockOwned(requestId.toString(), owner).orElseThrow(LimitService::notFound);
        replay = replay(owner, key, "DECIDE", fingerprint);
        if (replay != null) return replay;
        if (request.getStatus() != RequestStatus.PENDING) throw conflict("Request is already resolved");
        Instant now = now();
        RequestStatus status = decision == DecisionRequest.Decision.APPROVE ? RequestStatus.APPROVED : RequestStatus.DECLINED;
        BigDecimal before = account.currentLimit(now);
        if (status == RequestStatus.APPROVED) {
            if (account.temporaryActive(now)) throw conflict("Wait for the simulated temporary limit to expire");
            if (request.getRequestedLimit().compareTo(account.getUsedAmount()) < 0
                    || request.getRequestedLimit().compareTo(before) == 0) {
                throw conflict("Request no longer satisfies simulated policy");
            }
            account.apply(request.getRequestedLimit(), request.getRequestType(), request.getDurationDays(), now);
        }
        request.resolve(status, now);
        history.save(LimitHistory.limit(account, owner, status.name(), request.getId(), before,
                status == RequestStatus.APPROVED ? account.currentLimit(now) : null,
                status == RequestStatus.APPROVED && account.temporaryActive(now) ? account.getTemporaryUntil() : null, now));
        return saveCommand(owner, key, "DECIDE", fingerprint, request.getId(), status.name());
    }

    @Transactional
    public CommandResponse control(String owner, String key, UUID cardId, ControlType type, boolean enabled) {
        validateKey(key);
        String fingerprint = fingerprint(cardId, type, enabled);
        var replay = replay(owner, key, "CONTROL", fingerprint);
        if (replay != null) return replay;
        LimitAccount account = accounts.lockOwnedCard(cardId.toString(), owner).orElseThrow(LimitService::notFound);
        replay = replay(owner, key, "CONTROL", fingerprint);
        if (replay != null) return replay;
        boolean before = account.control(type);
        if (before != enabled) {
            account.setControl(type, enabled);
            history.save(LimitHistory.control(account, owner, type, before, enabled, now()));
        }
        return saveCommand(owner, key, "CONTROL", fingerprint, account.getCardId(), enabled ? "ENABLED" : "DISABLED");
    }

    private CommandResponse replay(String owner, String key, String operation, String fingerprint) {
        LimitCommand command = commands.findByOwnerAndRequestKey(owner, key).orElse(null);
        if (command == null) return null;
        if (!command.getRequestKey().equals(key) || !command.getOperation().equals(operation)
                || !command.getFingerprint().equals(fingerprint)) throw conflict("Idempotency key already used");
        return CommandResponse.from(command);
    }

    private CommandResponse saveCommand(String owner, String key, String operation, String fingerprint,
                                        String resultId, String resultStatus) {
        LimitCommand command = new LimitCommand(owner, key, operation, fingerprint, resultId, resultStatus);
        commands.saveAndFlush(command);
        return CommandResponse.from(command);
    }

    private static String fingerprint(Object... values) {
        StringBuilder builder = new StringBuilder();
        for (Object value : values) {
            String text = String.valueOf(value);
            builder.append(text.length()).append(':').append(text);
        }
        return builder.toString();
    }

    private static String money(BigDecimal amount) { return amount.setScale(2).toPlainString(); }
    private static Instant now() { return Instant.now().truncatedTo(ChronoUnit.MICROS); }

    private static void validateKey(String key) {
        if (key == null || !key.matches("[A-Za-z0-9._:-]{1,128}")) throw badRequest("Invalid idempotency key");
    }

    private static ResponseStatusException badRequest(String detail) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, detail);
    }

    private static ResponseStatusException conflict(String detail) {
        return new ResponseStatusException(HttpStatus.CONFLICT, detail);
    }
}
