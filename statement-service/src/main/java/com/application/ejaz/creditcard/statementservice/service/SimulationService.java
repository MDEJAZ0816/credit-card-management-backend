package com.application.ejaz.creditcard.statementservice.service;

import com.application.ejaz.creditcard.statementservice.dto.SimulateStatementRequest;
import com.application.ejaz.creditcard.statementservice.dto.StatementDetailResponse;
import com.application.ejaz.creditcard.statementservice.entity.Statement;
import com.application.ejaz.creditcard.statementservice.entity.StatementLine;
import com.application.ejaz.creditcard.statementservice.repository.StatementLineRepository;
import com.application.ejaz.creditcard.statementservice.repository.StatementRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@Profile("local")
public class SimulationService {
    private final StatementRepository statements;
    private final StatementLineRepository lines;
    private final CardOwnershipClient cards;

    public SimulationService(StatementRepository statements, StatementLineRepository lines, CardOwnershipClient cards) {
        this.statements = statements;
        this.lines = lines;
        this.cards = cards;
    }

    @Transactional
    public StatementDetailResponse create(String owner, String key, SimulateStatementRequest request, String authorization) {
        if (key == null || !key.matches("[A-Za-z0-9._:-]{1,128}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid idempotency key");
        }
        validateCycle(request);
        var existing = statements.findByOwnerAndIdempotencyKey(owner, key);
        if (existing.isPresent()) {
            Statement s = existing.get();
            List<StatementLine> storedLines = lines.findByStatementIdOrderByLineNumberAsc(s.getId());
            if (!sameRequest(s, storedLines, key, request)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key already used for a different request");
            }
            return StatementService.detail(s, storedLines);
        }
        cards.requireOwnedCard(request.cardId().toString(), authorization);
        Statement statement = Statement.simulate(owner, key, request);
        statements.saveAndFlush(statement);
        List<StatementLine> snapshot = new ArrayList<>();
        for (int i = 0; i < request.lines().size(); i++) {
            snapshot.add(new StatementLine(statement.getId(), i, request.lines().get(i)));
        }
        lines.saveAll(snapshot);
        return StatementService.detail(statement, snapshot);
    }

    private static void validateCycle(SimulateStatementRequest request) {
        if (request.cycleStart().isBefore(LocalDate.of(1900, 1, 1))
                || request.cycleEnd().isAfter(LocalDate.of(9999, 12, 10))
                || !request.cycleStart().isBefore(request.cycleEnd())
                || ChronoUnit.DAYS.between(request.cycleStart(), request.cycleEnd()) > 366
                || request.lines().stream().anyMatch(line -> line.occurredOn().isBefore(request.cycleStart())
                    || !line.occurredOn().isBefore(request.cycleEnd()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid cycle or line date");
        }
    }

    private static boolean sameRequest(Statement statement, List<StatementLine> stored, String key,
                                       SimulateStatementRequest request) {
        if (!statement.getIdempotencyKey().equals(key) || !statement.getCardId().equals(request.cardId().toString())
                || !statement.getCycleStart().equals(request.cycleStart()) || !statement.getCycleEnd().equals(request.cycleEnd())
                || !statement.getCurrency().equals(request.currency())
                || statement.getOpeningBalance().compareTo(request.openingBalance()) != 0
                || stored.size() != request.lines().size()) {
            return false;
        }
        for (int i = 0; i < stored.size(); i++) {
            var actual = stored.get(i);
            var expected = request.lines().get(i);
            if (!actual.getOccurredOn().equals(expected.occurredOn()) || actual.getType() != expected.type()
                    || !actual.getDescription().equals(expected.description())
                    || actual.getAmount().compareTo(expected.amount()) != 0) {
                return false;
            }
        }
        return true;
    }
}
