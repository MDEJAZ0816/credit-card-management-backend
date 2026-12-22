package com.application.ejaz.creditcard.transactionservice.service;

import com.application.ejaz.creditcard.transactionservice.dto.TransactionDetailResponse;
import com.application.ejaz.creditcard.transactionservice.dto.TransactionResponse;
import com.application.ejaz.creditcard.transactionservice.entity.CardTransaction;
import com.application.ejaz.creditcard.transactionservice.entity.TransactionStatus;
import com.application.ejaz.creditcard.transactionservice.repository.TransactionHistoryRepository;
import com.application.ejaz.creditcard.transactionservice.repository.TransactionRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class TransactionService {
    private final TransactionRepository transactions;
    private final TransactionHistoryRepository history;

    public TransactionService(TransactionRepository transactions, TransactionHistoryRepository history) {
        this.transactions = transactions;
        this.history = history;
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> search(String owner, String cardId, TransactionStatus status, String merchant,
                                            Instant from, Instant to, int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (from != null && to != null && !from.isBefore(to))
                || (merchant != null && (merchant.isBlank() || merchant.length() > 100))
                || (cardId != null && !cardId.matches("[0-9a-fA-F-]{36}"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid transaction filters");
        }
        Specification<CardTransaction> filters = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("owner"), owner));
            if (cardId != null) predicates.add(cb.equal(root.get("cardId"), cardId));
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("authorizedAt"), from));
            if (to != null) predicates.add(cb.lessThan(root.get("authorizedAt"), to));
            if (merchant != null) {
                String escaped = merchant.toLowerCase(Locale.ROOT).replace("\\", "\\\\")
                        .replace("%", "\\%").replace("_", "\\_");
                predicates.add(cb.like(cb.lower(root.get("merchant")), "%" + escaped + "%", '\\'));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return transactions.findAll(filters, PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "authorizedAt").and(Sort.by(Sort.Direction.DESC, "id"))))
                .map(TransactionResponse::from);
    }

    @Transactional(readOnly = true)
    public TransactionDetailResponse get(String owner, String id) {
        CardTransaction tx = transactions.findByIdAndOwner(id, owner).orElseThrow(TransactionService::notFound);
        return new TransactionDetailResponse(TransactionResponse.from(tx),
                history.findByTransactionIdOrderByOccurredAtAscIdAsc(id).stream()
                        .map(TransactionDetailResponse.StatusEvent::from).toList());
    }

    static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found");
    }
}
