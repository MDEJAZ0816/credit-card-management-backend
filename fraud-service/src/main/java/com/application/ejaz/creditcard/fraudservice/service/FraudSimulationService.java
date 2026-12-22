package com.application.ejaz.creditcard.fraudservice.service;

import com.application.ejaz.creditcard.fraudservice.dto.FraudDtos.*;
import com.application.ejaz.creditcard.fraudservice.entity.*;
import com.application.ejaz.creditcard.fraudservice.repository.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@Profile("local")
public class FraudSimulationService {
    private final FraudAlertRepository alerts;
    private final FraudCaseRepository cases;
    private final FraudHistoryRepository history;
    private final FraudCommandRepository commands;
    private final SyntheticTransactionClient transactions;

    public FraudSimulationService(FraudAlertRepository alerts, FraudCaseRepository cases,
            FraudHistoryRepository history, FraudCommandRepository commands, SyntheticTransactionClient transactions) {
        this.alerts = alerts;
        this.cases = cases;
        this.history = history;
        this.commands = commands;
        this.transactions = transactions;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommandResponse create(String owner, String key, UUID transactionId, String authorization) {
        String fingerprint = transactionId.toString();
        Optional<CommandResponse> replay = replay(owner, key, "CREATE", fingerprint);
        if (replay.isPresent()) return replay.get();
        UUID cardId = transactions.requireEligibleTransaction(transactionId, authorization);
        if (alerts.existsByTransactionId(fingerprint)) throw conflict("Transaction already has an alert");
        Instant now = Instant.now();
        FraudAlert alert = alerts.save(new FraudAlert(owner, cardId.toString(), fingerprint, now));
        history.save(new FraudHistory(alert.getId(), null, "SIMULATED_ALERT_RAISED", "SIMULATOR", now));
        return remember(owner, key, "CREATE", fingerprint, alert.getId(), alert.getStatus().name());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommandResponse respond(String owner, String key, UUID alertId, CustomerResponse response) {
        String fingerprint = alertId + ":" + response.name();
        Optional<CommandResponse> replay = replay(owner, key, "RESPOND", fingerprint);
        if (replay.isPresent()) return replay.get();
        FraudAlert alert = alerts.lockOwned(alertId.toString(), owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Alert not found"));
        replay = replay(owner, key, "RESPOND", fingerprint);
        if (replay.isPresent()) return replay.get();
        if (alert.getStatus() != AlertStatus.CUSTOMER_ACTION_PENDING) throw conflict("Alert was already answered");
        Instant now = Instant.now();
        AlertStatus status = response == CustomerResponse.RECOGNIZED ? AlertStatus.RECOGNIZED : AlertStatus.NOT_RECOGNIZED;
        alert.respond(status, now);
        if (status == AlertStatus.NOT_RECOGNIZED) {
            FraudCase fraudCase = cases.save(new FraudCase(alert.getId(), owner, now));
            history.save(new FraudHistory(alert.getId(), fraudCase.getId(),
                    "CUSTOMER_DENIED_CASE_CREATED", "CUSTOMER", now));
        } else {
            history.save(new FraudHistory(alert.getId(), null, "CUSTOMER_RECOGNIZED", "CUSTOMER", now));
        }
        return remember(owner, key, "RESPOND", fingerprint, alert.getId(), status.name());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommandResponse transition(String owner, String key, UUID caseId, CaseStatus next) {
        String fingerprint = caseId + ":" + next.name();
        Optional<CommandResponse> replay = replay(owner, key, "CASE_TRANSITION", fingerprint);
        if (replay.isPresent()) return replay.get();
        FraudCase fraudCase = cases.lockOwned(caseId.toString(), owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Case not found"));
        replay = replay(owner, key, "CASE_TRANSITION", fingerprint);
        if (replay.isPresent()) return replay.get();
        if (!fraudCase.canTransition(next)) throw conflict("Invalid case transition");
        Instant now = Instant.now();
        fraudCase.transition(next, now);
        history.save(new FraudHistory(fraudCase.getAlertId(), fraudCase.getId(),
                "SIMULATED_CASE_" + next.name(), "SIMULATED_ANALYST", now));
        return remember(owner, key, "CASE_TRANSITION", fingerprint, fraudCase.getId(), next.name());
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
        commands.save(new FraudCommand(owner, key, operation, fingerprint, id, status));
        return new CommandResponse(id, status, true);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
