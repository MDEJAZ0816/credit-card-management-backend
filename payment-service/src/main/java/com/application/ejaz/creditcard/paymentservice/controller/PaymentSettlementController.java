package com.application.ejaz.creditcard.paymentservice.controller;

import com.application.ejaz.creditcard.paymentservice.dto.PaymentSettlementResponse;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentSettlement;
import com.application.ejaz.creditcard.paymentservice.service.PaymentSettlementService;
import com.application.ejaz.creditcard.paymentservice.service.PaymentSettlementExecutionService;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("local")
@RequestMapping("/internal/payments/settlements")
public class PaymentSettlementController {

    private final PaymentSettlementService settlementService;
    private final PaymentSettlementExecutionService executionService;

    public PaymentSettlementController(
            PaymentSettlementService settlementService,
            PaymentSettlementExecutionService executionService
    ) {
        this.settlementService = settlementService;
        this.executionService = executionService;
    }

    // ==========================================
    // 1. PREPARE SETTLEMENT
    // ==========================================

    @PostMapping("/{paymentId}/prepare")
    public ResponseEntity<PaymentSettlementResponse> prepareSettlement(
            @PathVariable String paymentId
    ) {

        PaymentSettlement settlement =
                settlementService.prepareSettlement(paymentId);

        return ResponseEntity.ok(
                PaymentSettlementResponse.from(settlement)
        );
    }

    // ==========================================
    // 2. MARK CAPTURE_PENDING
    // ==========================================

    @PostMapping("/{paymentId}/capture-pending")
    public ResponseEntity<PaymentSettlementResponse> markCapturePending(
            @PathVariable String paymentId
    ) {

        PaymentSettlement settlement =
                executionService.markCapturePending(paymentId);

        return ResponseEntity.ok(
                PaymentSettlementResponse.from(settlement)
        );
    }

    // ==========================================
    // 3. VALIDATE CAPTURE READINESS
    // ==========================================

    @GetMapping("/{paymentId}/capture-readiness")
    public ResponseEntity<PaymentSettlementResponse> validateCaptureReadiness(
            @PathVariable String paymentId
    ) {

        PaymentSettlement settlement =
                executionService.validateCaptureReadiness(paymentId);

        return ResponseEntity.ok(
                PaymentSettlementResponse.from(settlement)
        );
    }

    // ==========================================
    // 4. RECONCILE CAPTURE STATE
    // ==========================================

    @PostMapping("/{paymentId}/reconcile-capture")
    public ResponseEntity<PaymentSettlementResponse> reconcileCapture(
            @PathVariable String paymentId
    ) {

        PaymentSettlement settlement =
                executionService.reconcileCapture(paymentId);

        return ResponseEntity.ok(
                PaymentSettlementResponse.from(settlement)
        );
    }

    // ==========================================
    // 5. EXECUTE CREDIT CAPTURE
    // ==========================================

    // Internal service operation.
    // Requires PAYMENT_CAPTURE_EXECUTE authorization.
    @PostMapping("/{paymentId}/execute-capture")
    public ResponseEntity<PaymentSettlementResponse> executeCapture(
            @PathVariable String paymentId
    ) {

        PaymentSettlement settlement =
                executionService.executeCapture(paymentId);

        return ResponseEntity.ok(
                PaymentSettlementResponse.from(settlement)
        );
    }
}