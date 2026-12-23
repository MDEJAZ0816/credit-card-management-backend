package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.entity.PaymentTransactionSync;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentTransactionSyncRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaymentTransactionSyncRecoveryService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    PaymentTransactionSyncRecoveryService.class
            );

    private static final int MAX_ATTEMPTS = 3;

    private static final int STALE_THRESHOLD_MINUTES = 5;

    private static final int RETRY_DELAY_SECONDS = 30;

    private final PaymentTransactionSyncRepository syncRepository;
    private final PaymentTransactionSyncService syncService;
    private final TransactionTemplate transactionTemplate;

    public PaymentTransactionSyncRecoveryService(
            PaymentTransactionSyncRepository syncRepository,
            PaymentTransactionSyncService syncService,
            TransactionTemplate transactionTemplate
    ) {
        this.syncRepository = syncRepository;
        this.syncService = syncService;
        this.transactionTemplate = transactionTemplate;
    }

    // Recover stale synchronization attempts.
    // Does not execute credit capture.
    public void recoverStaleSynchronizations() {

        LocalDateTime cutoffTime =
                LocalDateTime.now()
                        .minusMinutes(STALE_THRESHOLD_MINUTES);

        List<PaymentTransactionSync> staleRecords =
                syncRepository.findStaleInProgress(cutoffTime);

        for (PaymentTransactionSync record : staleRecords) {

            try {

                Integer updatedRows = transactionTemplate.execute(
                        status -> syncRepository.markStaleForRecovery(
                                record.getPaymentId(),
                                cutoffTime,
                                LocalDateTime.now()
                        )
                );

                if (updatedRows != null && updatedRows == 1) {

                    logger.warn(
                            "Stale synchronization marked for recovery: paymentId={}, transactionId={}",
                            record.getPaymentId(),
                            record.getTransactionId()
                    );
                }

            } catch (Exception ex) {

                logger.error(
                        "Failed to recover stale synchronization: paymentId={}, errorType={}",
                        record.getPaymentId(),
                        ex.getClass().getSimpleName()
                );
            }
        }
    }

    // Retry eligible synchronization records.
    // Each attempt is claimed atomically by PaymentTransactionSyncService.
    public void retryFailedSynchronizations() {

        LocalDateTime retryCutoff =
                LocalDateTime.now()
                        .minusSeconds(RETRY_DELAY_SECONDS);

        List<PaymentTransactionSync> retryableRecords =
                syncRepository.findRetryableSynchronizations(
                        MAX_ATTEMPTS
                );

        for (PaymentTransactionSync record : retryableRecords) {

            if (record.getUpdatedAt() == null
                    || record.getUpdatedAt().isAfter(retryCutoff)) {

                continue;
            }

            try {

                logger.info(
                        "Retrying transaction synchronization: paymentId={}, attemptCount={}",
                        record.getPaymentId(),
                        record.getAttemptCount()
                );

                PaymentTransactionSync result =
                        syncService.synchronizePayment(
                                record.getPaymentId()
                        );

                logger.info(
                        "Transaction synchronization recovery completed: paymentId={}, status={}",
                        record.getPaymentId(),
                        result.getStatus()
                );

            } catch (Exception ex) {

                logger.warn(
                        "Transaction synchronization recovery failed: paymentId={}, errorType={}",
                        record.getPaymentId(),
                        ex.getClass().getSimpleName()
                );
            }
        }
    }

    // Execute one recovery cycle.
    // Intended for a future scheduler or controlled internal operation.
    public void runRecoveryCycle() {

        logger.info(
                "Starting payment transaction synchronization recovery"
        );

        recoverStaleSynchronizations();

        retryFailedSynchronizations();

        logger.info(
                "Payment transaction synchronization recovery cycle finished"
        );
    }
}