package com.application.ejaz.creditcard.limitservice.repository;

import com.application.ejaz.creditcard.limitservice.entity.CreditReservation;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CreditReservationRepository
        extends JpaRepository<CreditReservation, String> {

    // Find a reservation using its transaction ID
    Optional<CreditReservation> findByTransactionId(
            String transactionId
    );

    // Prevent duplicate reservations for the same transaction
    boolean existsByTransactionId(
            String transactionId
    );

    // Retrieve all reservations associated with a card
    List<CreditReservation> findByCardId(
            String cardId
    );

    // Retrieve reservations based on their status
    List<CreditReservation> findByCardIdAndStatus(
            String cardId,
            String status
    );

    // Retrieve a reservation belonging to a specific customer
    Optional<CreditReservation> findByTransactionIdAndCustomerEmail(
            String transactionId,
            String customerEmail
    );

    // NEW: Lock reservation for financial state transitions.
    // Must be called inside an active transaction.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM CreditReservation r
            WHERE r.transactionId = :transactionId
            """)
    Optional<CreditReservation> findByTransactionIdForUpdate(
            @Param("transactionId") String transactionId
    );
}