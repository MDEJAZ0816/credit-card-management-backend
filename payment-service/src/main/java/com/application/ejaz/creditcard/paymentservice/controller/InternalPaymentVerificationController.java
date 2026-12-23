package com.application.ejaz.creditcard.paymentservice.controller;

import com.application.ejaz.creditcard.paymentservice.DTO.PaymentVerificationResponse;
import com.application.ejaz.creditcard.paymentservice.service.PaymentVerificationService;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("local")
@RequestMapping("/internal/payments/transactions")
public class InternalPaymentVerificationController {

    private final PaymentVerificationService paymentVerificationService;

    public InternalPaymentVerificationController(
            PaymentVerificationService paymentVerificationService
    ) {
        this.paymentVerificationService = paymentVerificationService;
    }

    // Read-only payment verification for Transaction Service.
    // Requires PAYMENT_VERIFY service authorization.
    @GetMapping("/{transactionId}/verification")
    public ResponseEntity<PaymentVerificationResponse> verifyPayment(
            @PathVariable String transactionId
    ) {

        PaymentVerificationResponse response =
                paymentVerificationService.verifyCompletedPayment(
                        transactionId
                );

        return ResponseEntity.ok(response);
    }
}