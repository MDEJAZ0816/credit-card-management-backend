package com.application.ejaz.creditcard.rewardservice.controller;

import com.application.ejaz.creditcard.rewardservice.DTO.RewardRedemptionRequest;
import com.application.ejaz.creditcard.rewardservice.DTO.RewardRedemptionResponse;
import com.application.ejaz.creditcard.rewardservice.service.RewardRedemptionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rewards/me/redemptions")
public class RewardRedemptionController {

    private final RewardRedemptionService redemptionService;

    public RewardRedemptionController(
            RewardRedemptionService redemptionService
    ) {
        this.redemptionService = redemptionService;
    }

    // Create a pending redemption
    @PostMapping
    public ResponseEntity<RewardRedemptionResponse> requestRedemption(
            Authentication authentication,
            @Valid @RequestBody RewardRedemptionRequest request
    ) {
        RewardRedemptionResponse response =
                redemptionService.requestRedemption(
                        authentication.getName(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Retrieve authenticated customer's redemption history
    @GetMapping
    public ResponseEntity<List<RewardRedemptionResponse>> getMyRedemptions(
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                redemptionService.getMyRedemptions(
                        authentication.getName()
                )
        );
    }

    // Retrieve a specific redemption belonging to the customer
    @GetMapping("/{redemptionId}")
    public ResponseEntity<RewardRedemptionResponse> getRedemptionById(
            Authentication authentication,
            @PathVariable String redemptionId
    ) {
        return ResponseEntity.ok(
                redemptionService.getMyRedemptionById(
                        authentication.getName(),
                        redemptionId
                )
        );
    }
}