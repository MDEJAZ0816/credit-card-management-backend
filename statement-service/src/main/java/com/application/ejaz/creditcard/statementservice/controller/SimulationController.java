package com.application.ejaz.creditcard.statementservice.controller;

import com.application.ejaz.creditcard.statementservice.dto.SimulateStatementRequest;
import com.application.ejaz.creditcard.statementservice.dto.StatementDetailResponse;
import com.application.ejaz.creditcard.statementservice.service.SimulationService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("local")
@RequestMapping("/api/statements/simulations")
public class SimulationController {
    private final SimulationService simulations;

    public SimulationController(SimulationService simulations) {
        this.simulations = simulations;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StatementDetailResponse create(Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody SimulateStatementRequest request) {
        return simulations.create(authentication.getName(), key, request, authorization);
    }
}
