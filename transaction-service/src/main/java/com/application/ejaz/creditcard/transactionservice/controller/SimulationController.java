package com.application.ejaz.creditcard.transactionservice.controller;

import com.application.ejaz.creditcard.transactionservice.dto.SimulateTransactionRequest;
import com.application.ejaz.creditcard.transactionservice.dto.SimulationResponse;
import com.application.ejaz.creditcard.transactionservice.entity.TransactionStatus;
import com.application.ejaz.creditcard.transactionservice.service.SimulationService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("local")
@RequestMapping("/api/transactions/simulations")
public class SimulationController {
    private final SimulationService simulations;

    public SimulationController(SimulationService simulations) {
        this.simulations = simulations;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SimulationResponse create(Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody SimulateTransactionRequest request) {
        return simulations.create(authentication.getName(), key, request, authorization);
    }

    @PostMapping("/{id}/post")
    public SimulationResponse post(Authentication authentication, @PathVariable String id,
                                   @RequestHeader("Idempotency-Key") String key) {
        return simulations.transition(authentication.getName(), id, key, TransactionStatus.POSTED);
    }

    @PostMapping("/{id}/reverse")
    public SimulationResponse reverse(Authentication authentication, @PathVariable String id,
                                      @RequestHeader("Idempotency-Key") String key) {
        return simulations.transition(authentication.getName(), id, key, TransactionStatus.REVERSED);
    }
}
