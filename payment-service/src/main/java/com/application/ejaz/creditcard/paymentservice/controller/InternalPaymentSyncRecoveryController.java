package com.application.ejaz.creditcard.paymentservice.controller;

import com.application.ejaz.creditcard.paymentservice.service.PaymentTransactionSyncRecoveryService;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("local")
@RequestMapping("/internal/payments/synchronization")
public class InternalPaymentSyncRecoveryController {

    private final PaymentTransactionSyncRecoveryService recoveryService;

    public InternalPaymentSyncRecoveryController(
            PaymentTransactionSyncRecoveryService recoveryService
    ) {
        this.recoveryService = recoveryService;
    }

    // Execute one controlled synchronization recovery cycle.
    // Requires PAYMENT_SYNC_RECOVER service authorization.
    @PostMapping("/recover")
    public ResponseEntity<String> recoverSynchronizations() {

        recoveryService.runRecoveryCycle();

        return ResponseEntity.ok(
                "Payment transaction synchronization recovery cycle completed"
        );
    }
}