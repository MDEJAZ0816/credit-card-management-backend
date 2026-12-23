package com.application.ejaz.creditcard.paymentservice.controller;

import com.application.ejaz.creditcard.paymentservice.DTO.PaymentResponse;
import com.application.ejaz.creditcard.paymentservice.service.PaymentCompletionOrchestrationService;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("local")
@RequestMapping("/internal/payments")
public class InternalPaymentCompletionController {

    private final PaymentCompletionOrchestrationService orchestrationService;

    public InternalPaymentCompletionController(
            PaymentCompletionOrchestrationService orchestrationService
    ) {
        this.orchestrationService = orchestrationService;
    }

    // Complete payment and synchronize Transaction Service.
    // Requires PAYMENT_COMPLETE service authorization.
    @PostMapping("/{paymentId}/complete")
    public ResponseEntity<PaymentResponse> completePayment(
            @PathVariable String paymentId
    ) {

        PaymentResponse response =
                orchestrationService.completePaymentAndSynchronize(paymentId);

        return ResponseEntity.ok(response);
    }
}