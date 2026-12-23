package com.application.ejaz.creditcard.paymentservice.controller;

import com.application.ejaz.creditcard.paymentservice.dto.PaymentSettlementResponse;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentSettlement;
import com.application.ejaz.creditcard.paymentservice.service.PaymentSettlementExecutionService;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile("local")
@RequestMapping("/internal/payments/recovery")
public class LocalCaptureRecoveryController {

    // Restricted to the known local recovery-test payment.
    private static final String RECOVERY_PAYMENT_ID =
            "5895c1b5-59ab-46a2-85e2-31eed503184a";

    private static final String INCIDENT_REFERENCE =
            "CARDWISE-LOCAL-CAPTURE-AUTH-403-20261223";

    private final PaymentSettlementExecutionService executionService;

    public LocalCaptureRecoveryController(
            PaymentSettlementExecutionService executionService
    ) {
        this.executionService = executionService;
    }

    // Restore capture eligibility only for the verified local incident.
    // Requires PAYMENT_CAPTURE_RECOVER service authorization.
    // Does not execute credit capture.
    @PostMapping("/{paymentId}/restore-capture-pending")
    public ResponseEntity<PaymentSettlementResponse> restoreCapturePending(
            @PathVariable String paymentId
    ) {

        if (!RECOVERY_PAYMENT_ID.equals(paymentId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Recovery is restricted to the verified local test payment"
            );
        }

        PaymentSettlement settlement =
                executionService.recoverCaptureAfterVerifiedFailure(
                        paymentId,
                        true,
                        INCIDENT_REFERENCE
                );

        return ResponseEntity.ok(
                PaymentSettlementResponse.from(settlement)
        );
    }
}