package com.application.ejaz.creditcard.transactionservice.controller;

import com.application.ejaz.creditcard.transactionservice.dto.TransactionDetailResponse;
import com.application.ejaz.creditcard.transactionservice.dto.TransactionResponse;
import com.application.ejaz.creditcard.transactionservice.entity.TransactionStatus;
import com.application.ejaz.creditcard.transactionservice.service.TransactionService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
    private final TransactionService transactions;

    public TransactionController(TransactionService transactions) {
        this.transactions = transactions;
    }

    @GetMapping
    public Page<TransactionResponse> search(Authentication authentication,
            @RequestParam(required = false) String cardId, @RequestParam(required = false) TransactionStatus status,
            @RequestParam(required = false) String merchant, @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return transactions.search(authentication.getName(), cardId, status, merchant, from, to, page, size);
    }

    @GetMapping("/{id}")
    public TransactionDetailResponse get(Authentication authentication, @PathVariable String id) {
        return transactions.get(authentication.getName(), id);
    }
}
