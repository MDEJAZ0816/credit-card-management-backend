package com.application.ejaz.creditcard.transactionservice.controller;

import com.application.ejaz.creditcard.transactionservice.dto.TransactionResponse;
import com.application.ejaz.creditcard.transactionservice.service.TransactionCompletionService;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("local")
@RequestMapping("/internal/transactions")
public class InternalTransactionCompletionController {

    private final TransactionCompletionService completionService;

    public InternalTransactionCompletionController(
            TransactionCompletionService completionService
    ) {
        this.completionService = completionService;
    }

    // Complete a purchase only after verified payment success.
    // Requires TRANSACTION_COMPLETE service authorization.
    @PostMapping("/{transactionId}/complete")
    public ResponseEntity<TransactionResponse> completeTransaction(
            @PathVariable String transactionId
    ) {

        TransactionResponse response =
                completionService.completePurchase(transactionId);

        return ResponseEntity.ok(response);
    }
}