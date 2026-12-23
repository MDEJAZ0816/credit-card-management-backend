package com.application.ejaz.creditcard.transactionservice.controller;

import com.application.ejaz.creditcard.transactionservice.dto.TransactionResponse;
import com.application.ejaz.creditcard.transactionservice.service.TransactionService;

import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@Profile("local")
@RequestMapping("/internal/transactions")
public class InternalStatementTransactionController {

    private final TransactionService transactionService;

    public InternalStatementTransactionController(
            TransactionService transactionService
    ) {
        this.transactionService = transactionService;
    }

    // Internal API for Statement Service
    // Requires PERMISSION_TRANSACTION_STATEMENT_READ
    @GetMapping("/cards/{cardId}/statement")
    public ResponseEntity<List<TransactionResponse>> getStatementTransactions(
            @PathVariable String cardId,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime from,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime to
    ) {

        List<TransactionResponse> transactions =
                transactionService.getStatementTransactions(
                        cardId,
                        from,
                        to
                );

        return ResponseEntity.ok(transactions);
    }
}