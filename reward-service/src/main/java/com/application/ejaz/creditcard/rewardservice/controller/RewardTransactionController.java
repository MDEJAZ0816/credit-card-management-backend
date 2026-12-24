package com.application.ejaz.creditcard.rewardservice.controller;

import com.application.ejaz.creditcard.rewardservice.DTO.RewardTransactionResponse;
import com.application.ejaz.creditcard.rewardservice.repository.RewardTransactionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/rewards")
public class RewardTransactionController {

    private final RewardTransactionRepository transactionRepository;

    public RewardTransactionController(
            RewardTransactionRepository transactionRepository
    ) {
        this.transactionRepository = transactionRepository;
    }

    // ==========================================
    // CUSTOMER: VIEW MY REWARD HISTORY
    // ==========================================

    @GetMapping("/me/transactions")
    public ResponseEntity<List<RewardTransactionResponse>>
    getMyRewardTransactions(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required"
            );
        }

        String customerEmail = authentication.getName();

        List<RewardTransactionResponse> transactions =
                transactionRepository
                        .findByCustomerEmailOrderByCreatedAtDesc(
                                customerEmail
                        )
                        .stream()
                        .map(RewardTransactionResponse::from)
                        .toList();

        return ResponseEntity.ok(transactions);
    }
}