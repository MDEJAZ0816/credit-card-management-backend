package com.application.ejaz.creditcard.rewardsservice.service;

import com.application.ejaz.creditcard.rewardsservice.dto.AccrualBalance;
import com.application.ejaz.creditcard.rewardsservice.dto.RewardDtos.*;
import com.application.ejaz.creditcard.rewardsservice.entity.EntryType;
import com.application.ejaz.creditcard.rewardsservice.entity.RewardAccount;
import com.application.ejaz.creditcard.rewardsservice.repository.RewardAccountRepository;
import com.application.ejaz.creditcard.rewardsservice.repository.RewardEntryRepository;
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
public class RewardService {
    private final RewardAccountRepository accounts;
    private final RewardEntryRepository entries;

    public RewardService(RewardAccountRepository accounts, RewardEntryRepository entries) {
        this.accounts = accounts;
        this.entries = entries;
    }

    @Transactional(readOnly = true)
    public BalanceResponse balance(String owner, UUID cardId) {
        RewardAccount account = owned(owner, cardId);
        Instant now = Instant.now();
        long available = 0;
        for (AccrualBalance accrual : entries.balances(account.getId(), EntryType.ACCRUAL)) {
            long remaining = remaining(accrual);
            if (accrual.expiresAt().isAfter(now)) available = Math.addExact(available, remaining);
        }
        return new BalanceResponse(cardId.toString(), available, true, "synthetic-v1");
    }

    @Transactional(readOnly = true)
    public Page<LedgerResponse> ledger(String owner, UUID cardId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        }
        RewardAccount account = owned(owner, cardId);
        return entries.findByAccountId(account.getId(),
                PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")))
                .map(LedgerResponse::from);
    }

    private RewardAccount owned(String owner, UUID cardId) {
        return accounts.findByCardIdAndOwner(cardId.toString(), owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rewards account not found"));
    }

    static long remaining(AccrualBalance accrual) {
        long remaining = accrual.remaining();
        if (remaining < 0) throw new IllegalStateException("Rewards ledger allocation exceeds accrual");
        return remaining;
    }
}
