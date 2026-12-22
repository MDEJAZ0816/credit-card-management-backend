package com.application.ejaz.creditcard.transactionservice.repository;

import com.application.ejaz.creditcard.transactionservice.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, String> {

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
}