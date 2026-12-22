package com.application.ejaz.creditcard.limitsservice.service;

import com.application.ejaz.creditcard.limitsservice.dto.LimitHistoryResponse;
import com.application.ejaz.creditcard.limitsservice.dto.LimitRequestResponse;
import com.application.ejaz.creditcard.limitsservice.dto.LimitSummaryResponse;
import com.application.ejaz.creditcard.limitsservice.entity.LimitAccount;
import com.application.ejaz.creditcard.limitsservice.repository.LimitAccountRepository;
import com.application.ejaz.creditcard.limitsservice.repository.LimitHistoryRepository;
import com.application.ejaz.creditcard.limitsservice.repository.LimitRequestRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.UUID;

@Service
public class LimitService {
    private final LimitAccountRepository accounts;
    private final LimitRequestRepository requests;
    private final LimitHistoryRepository history;

    public LimitService(LimitAccountRepository accounts, LimitRequestRepository requests, LimitHistoryRepository history) {
        this.accounts = accounts;
        this.requests = requests;
        this.history = history;
    }

    @Transactional(readOnly = true)
    public LimitSummaryResponse summary(String owner, UUID cardId) {
        return LimitSummaryResponse.from(ownedAccount(owner, cardId), Instant.now());
    }

    @Transactional(readOnly = true)
    public Page<LimitRequestResponse> requests(String owner, int page, int size) {
        return requests.findByOwner(owner, paging(page, size)).map(LimitRequestResponse::from);
    }

    @Transactional(readOnly = true)
    public LimitRequestResponse request(String owner, String id) {
        return LimitRequestResponse.from(requests.findByIdAndOwner(id, owner).orElseThrow(LimitService::notFound));
    }

    @Transactional(readOnly = true)
    public Page<LimitHistoryResponse> history(String owner, UUID cardId, int page, int size) {
        return history.findByAccountId(ownedAccount(owner, cardId).getId(),
                PageRequest.of(validPage(page, size), size,
                        Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"))))
                .map(LimitHistoryResponse::from);
    }

    private LimitAccount ownedAccount(String owner, UUID cardId) {
        return accounts.findByCardIdAndOwner(cardId.toString(), owner).orElseThrow(LimitService::notFound);
    }

    private static PageRequest paging(int page, int size) {
        return PageRequest.of(validPage(page, size), size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
    }

    private static int validPage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size");
        }
        return page;
    }

    static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Limit resource not found");
    }
}
