package com.application.ejaz.creditcard.paymentservice.controller;

import com.application.ejaz.creditcard.paymentservice.DTO.ProcessingResult;
import com.application.ejaz.creditcard.paymentservice.service.PaymentProcessingService;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("local")
@RequestMapping("/internal/payments/simulation")
public class PaymentSimulationController {

    private final PaymentProcessingService paymentProcessingService;

    public PaymentSimulationController(
            PaymentProcessingService paymentProcessingService
    ) {
        this.paymentProcessingService = paymentProcessingService;
    }

    // Local simulation only. Does not settle payments.
    @PostMapping("/{paymentId}")
    public ResponseEntity<ProcessingResult> simulatePayment(
            @PathVariable String paymentId
    ) {
        ProcessingResult result =
                paymentProcessingService.simulatePayment(paymentId);

        return ResponseEntity.ok(result);
    }
}
