package com.application.ejaz.creditcard.rewardsservice.controller;

import com.application.ejaz.creditcard.rewardsservice.dto.RewardDtos.*;
import com.application.ejaz.creditcard.rewardsservice.service.RewardService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/rewards")
public class RewardController {
    private final RewardService rewards;
    public RewardController(RewardService rewards) { this.rewards = rewards; }

    @GetMapping("/cards/{cardId}")
    public BalanceResponse balance(Authentication auth, @PathVariable UUID cardId) {
        return rewards.balance(auth.getName(), cardId);
    }

    @GetMapping("/cards/{cardId}/ledger")
    public Page<LedgerResponse> ledger(Authentication auth, @PathVariable UUID cardId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return rewards.ledger(auth.getName(), cardId, page, size);
    }

    @GetMapping("/catalogue")
    public List<CatalogueResponse> catalogue() {
        return Arrays.stream(CatalogueItem.values()).map(item -> new CatalogueResponse(item, item.cost(), true)).toList();
    }
}
