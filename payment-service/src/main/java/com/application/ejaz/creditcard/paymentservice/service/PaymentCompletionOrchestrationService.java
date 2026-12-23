package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.DTO.PaymentResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentCompletionOrchestrationService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    PaymentCompletionOrchestrationService.class
            );

    private final PaymentService paymentService;
    private final PaymentTransactionSyncService syncService;

    public PaymentCompletionOrchestrationService(
            PaymentService paymentService,
            PaymentTransactionSyncService syncService
    ) {
        this.paymentService = paymentService;
        this.syncService = syncService;
    }

    // Complete payment locally, then synchronize Transaction Service.
    // No database transaction spans the remote HTTP request.
    public PaymentResponse completePaymentAndSynchronize(
            String paymentId
    ) {

        // Step 1: Complete payment in its own database transaction
        PaymentResponse payment =
                paymentService.completeCapturedPayment(paymentId);

        if (!"SUCCESS".equals(payment.status())) {
            throw new IllegalStateException(
                    "Payment completion did not produce SUCCESS"
            );
        }

        // Step 2: Synchronize Transaction Service with persistent tracking
        try {

            syncService.synchronizePayment(paymentId);

            logger.info(
                    "Payment and transaction synchronization completed: paymentId={}, transactionId={}",
                    paymentId,
                    payment.transactionId()
            );

        } catch (ResponseStatusException ex) {

            logger.warn(
                    "Payment completed but transaction synchronization requires follow-up: paymentId={}, transactionId={}, status={}",
                    paymentId,
                    payment.transactionId(),
                    ex.getStatusCode()
            );

            // Payment remains SUCCESS.
            // Synchronization status is persisted for recovery.
            throw ex;
        }

        return payment;
    }
}