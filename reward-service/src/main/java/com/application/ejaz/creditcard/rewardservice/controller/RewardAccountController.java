package com.application.ejaz.creditcard.rewardservice.controller;

import com.application.ejaz.creditcard.rewardservice.DTO.RewardAccountResponse;
import com.application.ejaz.creditcard.rewardservice.entity.RewardAccount;
import com.application.ejaz.creditcard.rewardservice.repository.RewardAccountRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/rewards")
public class RewardAccountController {

    private final RewardAccountRepository accountRepository;

    public RewardAccountController(
            RewardAccountRepository accountRepository
    ) {
        this.accountRepository = accountRepository;
    }

    // ==========================================
    // CUSTOMER: VIEW MY REWARD ACCOUNT
    // ==========================================

    @GetMapping("/me")
    public ResponseEntity<RewardAccountResponse> getMyRewardAccount(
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

        RewardAccount account = accountRepository
                .findByCustomerEmail(customerEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reward account not found"
                ));

        return ResponseEntity.ok(
                RewardAccountResponse.from(account)
        );
    }
}
