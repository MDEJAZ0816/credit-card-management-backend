package com.application.ejaz.creditcard.paymentservice.repository;

import com.application.ejaz.creditcard.paymentservice.entity.Payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, String> {

    // Find a payment using its transaction ID
    Optional<Payment> findByTransactionId(String transactionId);

    // Prevent duplicate payment records
    boolean existsByTransactionId(String transactionId);

    // Retrieve payments belonging to a customer
    List<Payment> findByCustomerEmailOrderByCreatedAtDesc(
            String customerEmail
    );

    // Retrieve payments for a specific card owned by the customer
    List<Payment> findByCardIdAndCustomerEmailOrderByCreatedAtDesc(
            String cardId,
            String customerEmail
    );

    // Retrieve a payment only if it belongs to the customer
    Optional<Payment> findByIdAndCustomerEmail(
            String id,
            String customerEmail
    );

    // Retrieve payments by processing status
    List<Payment> findByCustomerEmailAndStatus(
            String customerEmail,
            String status
    );

    // Atomically complete a pending payment.
    // Returns 1 when updated, 0 when no eligible payment exists.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE Payment p
               SET p.status = 'SUCCESS',
                   p.updatedAt = :completedAt,
                   p.version = p.version + 1
             WHERE p.id = :paymentId
               AND p.status = 'PENDING'
            """)
    int completePendingPayment(
            @Param("paymentId") String paymentId,
            @Param("completedAt") LocalDateTime completedAt
    );
}