package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.client.TransactionCompletionClient;
import com.application.ejaz.creditcard.paymentservice.entity.Payment;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentTransactionSync;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentRepository;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentTransactionSyncRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class PaymentTransactionSyncService {

    private static final Logger logger =
            LoggerFactory.getLogger(PaymentTransactionSyncService.class);

    private final PaymentRepository paymentRepository;
    private final PaymentTransactionSyncRepository syncRepository;
    private final TransactionCompletionClient transactionCompletionClient;
    private final TransactionTemplate transactionTemplate;

    public PaymentTransactionSyncService(
            PaymentRepository paymentRepository,
            PaymentTransactionSyncRepository syncRepository,
            TransactionCompletionClient transactionCompletionClient,
            TransactionTemplate transactionTemplate
    ) {
        this.paymentRepository = paymentRepository;
        this.syncRepository = syncRepository;
        this.transactionCompletionClient = transactionCompletionClient;
        this.transactionTemplate = transactionTemplate;
    }

    // Synchronize a successfully completed payment.
    // No database transaction spans the remote HTTP request.
    public PaymentTransactionSync synchronizePayment(String paymentId) {

        // 1. Verify payment status
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));

        if (!"SUCCESS".equals(payment.getStatus())) {
            throw conflict(
                    "Payment must be SUCCESS before transaction synchronization"
            );
        }

        // 2. Create synchronization record if necessary
        transactionTemplate.executeWithoutResult(status -> {

            PaymentTransactionSync existing =
                    syncRepository.findByPaymentId(paymentId)
                            .orElse(null);

            if (existing == null) {

                PaymentTransactionSync sync =
                        new PaymentTransactionSync();

                sync.setPaymentId(payment.getId());
                sync.setTransactionId(payment.getTransactionId());
                sync.setStatus("PENDING");
                sync.setAttemptCount(0);

                syncRepository.saveAndFlush(sync);

            } else if (!payment.getTransactionId()
                    .equals(existing.getTransactionId())) {

                throw conflict(
                        "Synchronization record transaction mismatch"
                );
            }
        });

        // 3. Return immediately if already synchronized
        PaymentTransactionSync current =
                findSync(paymentId);

        if ("SYNCED".equals(current.getStatus())) {
            return current;
        }

        // 4. Atomically claim the attempt
        Integer claimedRows = transactionTemplate.execute(status ->
                syncRepository.claimSynchronization(
                        paymentId,
                        LocalDateTime.now(),
                        3
                )
        );

        if (claimedRows == null || claimedRows != 1) {

            throw conflict(
                    "Synchronization is already in progress or not eligible"
            );
        }

        logger.info(
                "Transaction synchronization claimed: paymentId={}, transactionId={}",
                paymentId,
                payment.getTransactionId()
        );

        // 5. Call Transaction Service after committing the claim
        try {

            transactionCompletionClient.completeTransaction(
                    payment.getTransactionId()
            );

        } catch (Exception ex) {

            logger.warn(
                    "Transaction synchronization failed: paymentId={}, errorType={}",
                    paymentId,
                    ex.getClass().getSimpleName()
            );

            markRetryRequired(
                    paymentId,
                    ex.getClass().getSimpleName()
            );

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Transaction synchronization requires reconciliation",
                    ex
            );
        }

        // 6. Mark synchronization as successful
        return markSynced(paymentId);
    }

    // Mark synchronization as completed
    private PaymentTransactionSync markSynced(String paymentId) {

        return transactionTemplate.execute(status -> {

            PaymentTransactionSync sync = findSync(paymentId);

            if ("SYNCED".equals(sync.getStatus())) {
                return sync;
            }

            if (!"IN_PROGRESS".equals(sync.getStatus())) {
                throw conflict(
                        "Synchronization is not IN_PROGRESS"
                );
            }

            sync.setStatus("SYNCED");
            sync.setCompletedAt(LocalDateTime.now());
            sync.setLastError(null);

            return syncRepository.saveAndFlush(sync);
        });
    }

    // Persist a failed or uncertain synchronization outcome
    private PaymentTransactionSync markRetryRequired(
            String paymentId,
            String error
    ) {

        return transactionTemplate.execute(status -> {

            PaymentTransactionSync sync = findSync(paymentId);

            if ("SYNCED".equals(sync.getStatus())) {
                return sync;
            }

            if (!"IN_PROGRESS".equals(sync.getStatus())) {
                throw conflict(
                        "Synchronization state changed unexpectedly"
                );
            }

            sync.setStatus("RETRY_REQUIRED");
            sync.setLastError(error);

            return syncRepository.saveAndFlush(sync);
        });
    }

    private PaymentTransactionSync findSync(String paymentId) {

        return syncRepository.findByPaymentId(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Synchronization record not found"
                ));
    }

    private ResponseStatusException conflict(String message) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }
}