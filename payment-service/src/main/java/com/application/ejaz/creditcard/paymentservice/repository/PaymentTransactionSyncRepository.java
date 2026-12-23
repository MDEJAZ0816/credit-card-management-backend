package com.application.ejaz.creditcard.paymentservice.repository;

import com.application.ejaz.creditcard.paymentservice.entity.PaymentTransactionSync;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentTransactionSyncRepository
        extends JpaRepository<PaymentTransactionSync, String> {

    // ==========================================
    // EXISTING LOOKUP METHODS
    // ==========================================

    Optional<PaymentTransactionSync> findByPaymentId(String paymentId);

    Optional<PaymentTransactionSync> findByTransactionId(
            String transactionId
    );

    boolean existsByPaymentId(String paymentId);

    List<PaymentTransactionSync> findByStatus(String status);

    List<PaymentTransactionSync> findByStatusIn(List<String> statuses);

    // ==========================================
    // EXISTING ATOMIC CLAIM
    // ==========================================

    // Atomically claim synchronization only when attempts remain.
// Prevents concurrent callers from exceeding the retry limit.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE PaymentTransactionSync s
           SET s.status = 'IN_PROGRESS',
               s.attemptCount = s.attemptCount + 1,
               s.lastAttemptAt = :attemptTime,
               s.lastError = null,
               s.updatedAt = :attemptTime,
               s.version = s.version + 1
         WHERE s.paymentId = :paymentId
           AND s.status IN ('PENDING', 'RETRY_REQUIRED')
           AND s.attemptCount < :maxAttempts
        """)
    int claimSynchronization(
            @Param("paymentId") String paymentId,
            @Param("attemptTime") LocalDateTime attemptTime,
            @Param("maxAttempts") int maxAttempts
    );


    // ==========================================
    // NEW: FIND RETRY-REQUIRED RECORDS
    // ==========================================

    // Retrieve failed synchronization records
    // with fewer than the maximum allowed attempts.
    @Query("""
            SELECT s
            FROM PaymentTransactionSync s
            WHERE s.status = 'RETRY_REQUIRED'
              AND s.attemptCount < :maxAttempts
            ORDER BY s.updatedAt ASC
            """)
    List<PaymentTransactionSync> findRetryableSynchronizations(
            @Param("maxAttempts") int maxAttempts
    );

    // ==========================================
    // NEW: FIND STALE IN_PROGRESS RECORDS
    // ==========================================

    // Retrieve records that may have been interrupted
    // by a crash or process termination.
    @Query("""
            SELECT s
            FROM PaymentTransactionSync s
            WHERE s.status = 'IN_PROGRESS'
              AND s.lastAttemptAt < :cutoffTime
            ORDER BY s.lastAttemptAt ASC
            """)
    List<PaymentTransactionSync> findStaleInProgress(
            @Param("cutoffTime") LocalDateTime cutoffTime
    );

    // ==========================================
    // NEW: MARK STALE ATTEMPT FOR RECOVERY
    // ==========================================

    // Atomically move a stale IN_PROGRESS record
    // to RETRY_REQUIRED without changing its attempt count.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE PaymentTransactionSync s
               SET s.status = 'RETRY_REQUIRED',
                   s.lastError = 'Previous synchronization attempt interrupted',
                   s.updatedAt = :recoveryTime,
                   s.version = s.version + 1
             WHERE s.paymentId = :paymentId
               AND s.status = 'IN_PROGRESS'
               AND s.lastAttemptAt < :cutoffTime
            """)
    int markStaleForRecovery(
            @Param("paymentId") String paymentId,
            @Param("cutoffTime") LocalDateTime cutoffTime,
            @Param("recoveryTime") LocalDateTime recoveryTime
    );
}