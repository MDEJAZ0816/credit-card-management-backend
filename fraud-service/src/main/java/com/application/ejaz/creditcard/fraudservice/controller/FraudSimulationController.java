package com.application.ejaz.creditcard.fraudservice.controller;

import com.application.ejaz.creditcard.fraudservice.dto.FraudDtos.*;
import com.application.ejaz.creditcard.fraudservice.service.FraudSimulationService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@Profile("local")
@RequestMapping("/api/fraud")
public class FraudSimulationController {
    private final FraudSimulationService simulations;

    public FraudSimulationController(FraudSimulationService simulations) { this.simulations = simulations; }

    @PostMapping("/simulations/alerts")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CommandResponse create(Authentication authentication, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody CreateAlertRequest request) {
        return simulations.create(authentication.getName(), key, request.transactionId(), authorization);
    }

    @PostMapping("/alerts/{id}/response")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CommandResponse respond(Authentication authentication, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody RespondRequest request) {
        return simulations.respond(authentication.getName(), key, id, request.response());
    }

    @PostMapping("/simulations/cases/{id}/status")
    public CommandResponse transition(Authentication authentication, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody CaseTransitionRequest request) {
        return simulations.transition(authentication.getName(), key, id, request.status());
    }
}
