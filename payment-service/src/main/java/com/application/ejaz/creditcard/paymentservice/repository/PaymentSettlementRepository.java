package com.application.ejaz.creditcard.paymentservice.repository;

import com.application.ejaz.creditcard.paymentservice.entity.PaymentSettlement;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentSettlementRepository
        extends JpaRepository<PaymentSettlement, String> {

    // Find settlement by payment ID
    Optional<PaymentSettlement> findByPaymentId(String paymentId);

    // Find settlement by transaction ID
    Optional<PaymentSettlement> findByTransactionId(String transactionId);

    // Check whether a payment already has a settlement
    boolean existsByPaymentId(String paymentId);

    // Find settlements in a particular state
    List<PaymentSettlement> findByStatus(String status);

    // Find settlements that require reconciliation
    List<PaymentSettlement> findByStatusIn(List<String> statuses);

    // Atomically claim settlement for credit capture.
    // Only one concurrent request can change CAPTURE_PENDING
    // to CAPTURE_IN_PROGRESS.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE PaymentSettlement s
               SET s.status = 'CAPTURE_IN_PROGRESS',
                   s.lastAttemptAt = :attemptTime,
                   s.updatedAt = :attemptTime,
                   s.version = s.version + 1
             WHERE s.paymentId = :paymentId
               AND s.status = 'CAPTURE_PENDING'
               AND s.processingOutcome = 'SUCCESS'
            """)
    int claimCapture(
            @Param("paymentId") String paymentId,
            @Param("attemptTime") LocalDateTime attemptTime
    );

    // Controlled recovery after a confirmed pre-dispatch capture failure.
// Caller must verify the payment, reservation and failure evidence first.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE PaymentSettlement s
           SET s.status = 'CAPTURE_PENDING',
               s.updatedAt = :recoveryTime,
               s.version = s.version + 1
         WHERE s.paymentId = :paymentId
           AND s.status = 'RECONCILIATION_REQUIRED'
           AND s.processingOutcome = 'SUCCESS'
           AND s.version = :expectedVersion
        """)
    int restoreCapturePendingAfterVerifiedFailure(
            @Param("paymentId") String paymentId,
            @Param("expectedVersion") Long expectedVersion,
            @Param("recoveryTime") LocalDateTime recoveryTime
    );

}