package com.application.ejaz.creditcard.transactionservice.service;

import com.application.ejaz.creditcard.transactionservice.dto.SimulateTransactionRequest;
import com.application.ejaz.creditcard.transactionservice.dto.SimulationResponse;
import com.application.ejaz.creditcard.transactionservice.entity.CardTransaction;
import com.application.ejaz.creditcard.transactionservice.entity.SimulationCommand;
import com.application.ejaz.creditcard.transactionservice.entity.TransactionHistory;
import com.application.ejaz.creditcard.transactionservice.entity.TransactionStatus;
import com.application.ejaz.creditcard.transactionservice.repository.SimulationCommandRepository;
import com.application.ejaz.creditcard.transactionservice.repository.TransactionHistoryRepository;
import com.application.ejaz.creditcard.transactionservice.repository.TransactionRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("local")
public class SimulationService {
    private final TransactionRepository transactions;
    private final TransactionHistoryRepository history;
    private final SimulationCommandRepository commands;
    private final CardOwnershipClient cards;

    public SimulationService(TransactionRepository transactions, TransactionHistoryRepository history,
                             SimulationCommandRepository commands, CardOwnershipClient cards) {
        this.transactions = transactions;
        this.history = history;
        this.commands = commands;
        this.cards = cards;
    }

    @Transactional
    public SimulationResponse create(String owner, String key, SimulateTransactionRequest request, String authorization) {
        validateKey(key);
        SimulationCommand existing = commands.findByOwnerAndRequestKey(owner, key).orElse(null);
        if (existing != null) {
            if (!existing.getOperation().equals("CREATE") || !existing.getCardId().equals(request.cardId())
                    || !existing.getMerchant().equals(request.merchant()) || !existing.getCurrency().equals(request.currency())
                    || existing.getAmount().compareTo(request.amount()) != 0) throw conflict();
            return response(existing);
        }
        cards.requireActiveCard(request.cardId(), authorization);
        CardTransaction tx = CardTransaction.simulate(owner, request.cardId(), request.merchant(),
                request.amount(), request.currency());
        transactions.saveAndFlush(tx);
        history.save(new TransactionHistory(tx));
        commands.saveAndFlush(new SimulationCommand(owner, key, "CREATE", tx));
        return new SimulationResponse(tx.getId(), tx.getStatus(), true);
    }

    @Transactional
    public SimulationResponse transition(String owner, String id, String key, TransactionStatus target) {
        validateKey(key);
        String operation = target == TransactionStatus.POSTED ? "POST" : "REVERSE";
        SimulationCommand existing = commands.findByOwnerAndRequestKey(owner, key).orElse(null);
        if (existing != null) return replayTransition(existing, operation, id);
        CardTransaction tx = transactions.findOwnedForUpdate(id, owner).orElseThrow(TransactionService::notFound);
        existing = commands.findByOwnerAndRequestKey(owner, key).orElse(null);
        if (existing != null) return replayTransition(existing, operation, id);
        if (tx.getStatus() != TransactionStatus.AUTHORIZED_PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transaction is not pending");
        }
        if (target == TransactionStatus.POSTED) tx.post();
        else if (target == TransactionStatus.REVERSED) tx.reverse();
        else throw new IllegalArgumentException("Unsupported simulation transition");
        history.save(new TransactionHistory(tx));
        commands.saveAndFlush(new SimulationCommand(owner, key, operation, tx));
        return new SimulationResponse(tx.getId(), target, true);
    }

    private static SimulationResponse replayTransition(SimulationCommand command, String operation, String id) {
        if (!command.getOperation().equals(operation) || !command.getTransactionId().equals(id)) throw conflict();
        return response(command);
    }

    private static SimulationResponse response(SimulationCommand command) {
        return new SimulationResponse(command.getTransactionId(), command.getResultStatus(), true);
    }

    private static void validateKey(String key) {
        if (key == null || !key.matches("[A-Za-z0-9._:-]{1,128}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid idempotency key");
        }
    }

    private static ResponseStatusException conflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key already used for a different request");
    }
}
