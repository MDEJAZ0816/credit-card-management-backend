package com.application.ejaz.creditcard.rewardsservice.controller;

import com.application.ejaz.creditcard.rewardsservice.dto.RewardDtos.*;
import com.application.ejaz.creditcard.rewardsservice.service.RewardSimulationService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@Profile("local")
@RequestMapping("/api/rewards/simulations")
public class RewardSimulationController {
    private final RewardSimulationService simulations;
    public RewardSimulationController(RewardSimulationService simulations) { this.simulations = simulations; }

    @PostMapping("/accounts")
    public CommandResponse initialize(Authentication auth, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody AccountRequest request) {
        return simulations.initialize(auth.getName(), key, request.cardId(), authorization);
    }

    @PostMapping("/accruals")
    public CommandResponse accrue(Authentication auth, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody AccrualRequest request) {
        return simulations.accrue(auth.getName(), key, request, authorization);
    }

    @PostMapping("/redemptions")
    public CommandResponse redeem(Authentication auth, @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody RedemptionRequest request) {
        return simulations.redeem(auth.getName(), key, request);
    }

    @PostMapping("/cards/{cardId}/accruals/{accrualId}/reversal")
    public CommandResponse reverse(Authentication auth, @RequestHeader("Idempotency-Key") String key,
            @PathVariable UUID cardId, @PathVariable UUID accrualId) {
        return simulations.reverse(auth.getName(), key, cardId, accrualId);
    }

    @PostMapping("/cards/{cardId}/expiry")
    public CommandResponse expire(Authentication auth, @RequestHeader("Idempotency-Key") String key,
            @PathVariable UUID cardId) {
        return simulations.expire(auth.getName(), key, cardId);
    }
}
