package com.application.ejaz.creditcard.transactionservice.repository;

import com.application.ejaz.creditcard.transactionservice.entity.Transaction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository
        extends JpaRepository<Transaction, String> {

    // Retrieve all transactions belonging to the authenticated customer
    List<Transaction> findByCustomerEmailOrderByCreatedAtDesc(
            String customerEmail
    );

    // Retrieve transactions for a specific card owned by the customer
    List<Transaction> findByCardIdAndCustomerEmailOrderByCreatedAtDesc(
            String cardId,
            String customerEmail
    );

    // Retrieve a transaction only if it belongs to the customer
    Optional<Transaction> findByIdAndCustomerEmail(
            String id,
            String customerEmail
    );

    // Find an existing request using its idempotency key
    Optional<Transaction> findByCustomerEmailAndIdempotencyKey(
            String customerEmail,
            String idempotencyKey
    );

    // Retrieve refunds associated with an original purchase
    List<Transaction> findByOriginalTransactionIdAndCustomerEmail(
            String originalTransactionId,
            String customerEmail
    );

    // NEW: Atomically complete a pending purchase transaction.
    // Returns 1 when updated, 0 when not eligible.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE Transaction t
               SET t.status = 'SUCCESS',
                   t.updatedAt = :completedAt,
                   t.version = t.version + 1
             WHERE t.id = :transactionId
               AND t.status = 'PENDING'
               AND t.transactionType = 'PURCHASE'
            """)
    int completePendingPurchase(
            @Param("transactionId") String transactionId,
            @Param("completedAt") LocalDateTime completedAt
    );

    // Retrieve successful purchase transactions for a statement period
    List<Transaction> findByCardIdAndTransactionTypeAndStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAsc(
            String cardId,
            String transactionType,
            String status,
            LocalDateTime from,
            LocalDateTime to
    );
}