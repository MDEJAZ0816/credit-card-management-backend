package com.application.ejaz.creditcard.rewardservice.controller;

import com.application.ejaz.creditcard.rewardservice.DTO.RewardTransactionResponse;
import com.application.ejaz.creditcard.rewardservice.entity.RewardTransaction;
import com.application.ejaz.creditcard.rewardservice.service.RewardEarningService;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("local")
@RequestMapping("/internal/rewards/transactions")
public class InternalRewardEarningController {

    private final RewardEarningService rewardEarningService;

    public InternalRewardEarningController(
            RewardEarningService rewardEarningService
    ) {
        this.rewardEarningService = rewardEarningService;
    }

    // ==========================================
    // INTERNAL: AWARD POINTS FOR VERIFIED PURCHASE
    // ==========================================
    // Requires PERMISSION_REWARD_EARN

    @PostMapping("/{transactionId}/earn")
    public ResponseEntity<RewardTransactionResponse> earnRewards(
            @PathVariable String transactionId
    ) {

        RewardTransaction rewardTransaction =
                rewardEarningService.earnForPurchase(transactionId);

        return ResponseEntity.ok(
                RewardTransactionResponse.from(rewardTransaction)
        );
    }
}