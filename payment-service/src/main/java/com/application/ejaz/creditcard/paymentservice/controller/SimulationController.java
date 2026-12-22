package com.application.ejaz.creditcard.paymentservice.controller;

import com.application.ejaz.creditcard.paymentservice.dto.PaymentResponse;
import com.application.ejaz.creditcard.paymentservice.dto.SimulatePaymentRequest;
import com.application.ejaz.creditcard.paymentservice.service.SimulationService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("local")
@RequestMapping("/api/payments/simulations")
public class SimulationController {
    private final SimulationService simulations;

    public SimulationController(SimulationService simulations) {
        this.simulations = simulations;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse create(Authentication authentication,
                                  @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                                  @RequestHeader("Idempotency-Key") String key,
                                  @Valid @RequestBody SimulatePaymentRequest request) {
        return simulations.create(authentication.getName(), key, request, authorization);
    }

    @PostMapping("/{id}/reconcile")
    public PaymentResponse reconcile(Authentication authentication, @PathVariable String id) {
        return simulations.reconcile(authentication.getName(), id);
    }
}
