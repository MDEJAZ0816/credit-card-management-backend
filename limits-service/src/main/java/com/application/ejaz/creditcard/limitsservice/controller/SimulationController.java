package com.application.ejaz.creditcard.limitsservice.controller;

import com.application.ejaz.creditcard.limitsservice.dto.*;
import com.application.ejaz.creditcard.limitsservice.entity.ControlType;
import com.application.ejaz.creditcard.limitsservice.service.SimulationService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@Profile("local")
@RequestMapping("/api/limits")
public class SimulationController {
    private final SimulationService simulations;

    public SimulationController(SimulationService simulations) {
        this.simulations = simulations;
    }

    @PostMapping("/simulations/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    public CommandResponse initialize(Authentication authentication, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody InitializeLimitRequest request) {
        return simulations.initialize(authentication.getName(), key, request, authorization);
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CommandResponse request(Authentication authentication, @RequestHeader("Idempotency-Key") String key,
                                   @Valid @RequestBody CreateLimitRequest request) {
        return simulations.create(authentication.getName(), key, request);
    }

    @PostMapping("/simulations/requests/{id}/decision")
    public CommandResponse decide(Authentication authentication, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody DecisionRequest request) {
        return simulations.decide(authentication.getName(), key, id, request.decision());
    }

    @PostMapping("/simulations/cards/{cardId}/controls/{type}")
    public CommandResponse control(Authentication authentication, @PathVariable UUID cardId, @PathVariable ControlType type,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody ControlRequest request) {
        return simulations.control(authentication.getName(), key, cardId, type, request.enabled());
    }
}
