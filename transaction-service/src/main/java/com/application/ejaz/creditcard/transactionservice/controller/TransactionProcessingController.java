package com.application.ejaz.creditcard.transactionservice.controller;

import com.application.ejaz.creditcard.transactionservice.dto.TransactionResponse;
import com.application.ejaz.creditcard.transactionservice.entity.Transaction;
import com.application.ejaz.creditcard.transactionservice.service.TransactionProcessingService;
import com.application.ejaz.creditcard.transactionservice.service.TransactionService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/transactions")
public class TransactionProcessingController {

    private final TransactionProcessingService processingService;
    private final TransactionService transactionService;

    public TransactionProcessingController(
            TransactionProcessingService processingService,
            TransactionService transactionService
    ) {
        this.processingService = processingService;
        this.transactionService = transactionService;
    }

    // Reserve credit for the authenticated customer's pending purchase
    @PostMapping("/{transactionId}/reserve")
    public ResponseEntity<TransactionResponse> reservePurchase(
            Authentication authentication,
            @PathVariable String transactionId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {

        if (authorization == null
                || !authorization.startsWith("Bearer ")) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Bearer token is required"
            );
        }

        String customerJwt = authorization.substring(7);

        // Retrieve transaction with customer ownership verification
        TransactionResponse ownedTransaction =
                transactionService.getTransactionById(
                        authentication.getName(),
                        transactionId
                );

        // Validate transaction and card, then reserve credit
        processingService.validateAndReservePurchase(
                transactionId,
                ownedTransaction.cardId(),
                authentication.getName(),
                customerJwt
        );

        // Return the current transaction details
        return ResponseEntity.ok(
                transactionService.getTransactionById(
                        authentication.getName(),
                        transactionId
                )
        );
    }
}