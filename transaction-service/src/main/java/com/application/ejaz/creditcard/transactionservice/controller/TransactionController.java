package com.application.ejaz.creditcard.transactionservice.controller;

import com.application.ejaz.creditcard.transactionservice.dto.TransactionRequest;
import com.application.ejaz.creditcard.transactionservice.dto.TransactionResponse;
import com.application.ejaz.creditcard.transactionservice.service.TransactionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    // 1. Create a pending purchase transaction
    @PostMapping("/purchases")
    public ResponseEntity<TransactionResponse> createPurchase(
            Authentication authentication,
            @Valid @RequestBody TransactionRequest request
    ) {

        TransactionResponse response = transactionService.createPurchase(
                authentication.getName(),
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. Get all transactions belonging to the logged-in customer
    @GetMapping
    public ResponseEntity<List<TransactionResponse>> getMyTransactions(
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                transactionService.getMyTransactions(
                        authentication.getName()
                )
        );
    }

    // 3. Get transactions for a specific card
    @GetMapping("/cards/{cardId}")
    public ResponseEntity<List<TransactionResponse>> getTransactionsByCard(
            Authentication authentication,
            @PathVariable String cardId
    ) {

        return ResponseEntity.ok(
                transactionService.getTransactionsByCard(
                        authentication.getName(),
                        cardId
                )
        );
    }

    // 4. Get a specific transaction by ID
    @GetMapping("/{transactionId}")
    public ResponseEntity<TransactionResponse> getTransactionById(
            Authentication authentication,
            @PathVariable String transactionId
    ) {

        return ResponseEntity.ok(
                transactionService.getTransactionById(
                        authentication.getName(),
                        transactionId
                )
        );
    }
}