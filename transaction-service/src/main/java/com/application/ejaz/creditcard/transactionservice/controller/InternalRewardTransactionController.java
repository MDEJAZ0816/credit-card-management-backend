package com.application.ejaz.creditcard.transactionservice.controller;

import com.application.ejaz.creditcard.transactionservice.dto.RewardTransactionVerificationResponse;
import com.application.ejaz.creditcard.transactionservice.entity.Transaction;
import com.application.ejaz.creditcard.transactionservice.repository.TransactionRepository;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile("local")
@RequestMapping("/internal/transactions")
public class InternalRewardTransactionController {

    private final TransactionRepository transactionRepository;

    public InternalRewardTransactionController(
            TransactionRepository transactionRepository
    ) {
        this.transactionRepository = transactionRepository;
    }

    // ==========================================
    // REWARD SERVICE: VERIFY TRANSACTION
    // ==========================================
    // Requires PERMISSION_TRANSACTION_REWARD_READ

    @GetMapping("/{transactionId}/reward-verification")
    @Transactional(readOnly = true)
    public ResponseEntity<RewardTransactionVerificationResponse>
    verifyTransactionForRewards(
            @PathVariable String transactionId
    ) {

        if (transactionId == null || transactionId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction ID is required"
            );
        }

        Transaction transaction = transactionRepository
                .findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"
                ));

        return ResponseEntity.ok(
                RewardTransactionVerificationResponse.from(transaction)
        );
    }
}