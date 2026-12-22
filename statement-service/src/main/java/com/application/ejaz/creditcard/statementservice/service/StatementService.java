package com.application.ejaz.creditcard.statementservice.service;

import com.application.ejaz.creditcard.statementservice.dto.StatementDetailResponse;
import com.application.ejaz.creditcard.statementservice.dto.StatementResponse;
import com.application.ejaz.creditcard.statementservice.entity.Statement;
import com.application.ejaz.creditcard.statementservice.entity.StatementLine;
import com.application.ejaz.creditcard.statementservice.repository.StatementLineRepository;
import com.application.ejaz.creditcard.statementservice.repository.StatementRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;

@Service
public class StatementService {
    private final StatementRepository statements;
    private final StatementLineRepository lines;

    public StatementService(StatementRepository statements, StatementLineRepository lines) {
        this.statements = statements;
        this.lines = lines;
    }

    @Transactional(readOnly = true)
    public Page<StatementResponse> list(String owner, UUID cardId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size");
        }
        PageRequest paging = PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<Statement> result = cardId == null ? statements.findByOwner(owner, paging)
                : statements.findByOwnerAndCardId(owner, cardId.toString(), paging);
        return result.map(StatementResponse::from);
    }

    @Transactional(readOnly = true)
    public StatementDetailResponse get(String owner, String id) {
        Statement statement = statements.findByIdAndOwner(id, owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Statement not found"));
        return detail(statement, lines.findByStatementIdOrderByLineNumberAsc(id));
    }

    static StatementDetailResponse detail(Statement statement, List<StatementLine> lines) {
        return new StatementDetailResponse(StatementResponse.from(statement),
                lines.stream().map(StatementDetailResponse.Line::from).toList());
    }
}
