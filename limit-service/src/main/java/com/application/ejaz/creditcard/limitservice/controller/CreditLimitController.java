package com.application.ejaz.creditcard.limitservice.controller;

import com.application.ejaz.creditcard.limitservice.DTO.CreditLimitRequest;
import com.application.ejaz.creditcard.limitservice.DTO.CreditLimitResponse;
import com.application.ejaz.creditcard.limitservice.service.CreditLimitService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/limits")
public class CreditLimitController {

    private final CreditLimitService creditLimitService;

    public CreditLimitController(CreditLimitService creditLimitService) {
        this.creditLimitService = creditLimitService;
    }

    // 1. ADMIN ONLY: Assign a credit limit
    @PostMapping("/assign")
    public ResponseEntity<CreditLimitResponse> assignCreditLimit(
            @Valid @RequestBody CreditLimitRequest request
    ) {

        CreditLimitResponse response =
                creditLimitService.assignCreditLimit(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. CUSTOMER: Get all credit limits belonging to the logged-in customer
    @GetMapping
    public ResponseEntity<List<CreditLimitResponse>> getMyCreditLimits(
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                creditLimitService.getMyCreditLimits(
                        authentication.getName()
                )
        );
    }

    // 3. CUSTOMER: Get credit limit for a specific owned card
    @GetMapping("/cards/{cardId}")
    public ResponseEntity<CreditLimitResponse> getMyCardLimit(
            Authentication authentication,
            @PathVariable String cardId
    ) {

        return ResponseEntity.ok(
                creditLimitService.getMyCardLimit(
                        authentication.getName(),
                        cardId
                )
        );
    }
}