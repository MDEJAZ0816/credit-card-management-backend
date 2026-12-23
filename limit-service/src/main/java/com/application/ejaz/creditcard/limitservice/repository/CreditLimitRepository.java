package com.application.ejaz.creditcard.limitservice.repository;

import com.application.ejaz.creditcard.limitservice.entity.CreditLimit;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CreditLimitRepository
        extends JpaRepository<CreditLimit, String> {

    // Find credit limit using the card ID
    Optional<CreditLimit> findByCardId(String cardId);

    // Find a credit limit only if it belongs to the customer
    Optional<CreditLimit> findByCardIdAndCustomerEmail(
            String cardId,
            String customerEmail
    );

    // Get all credit limits belonging to a customer
    List<CreditLimit> findByCustomerEmail(String customerEmail);

    // Check whether a card already has a credit limit
    boolean existsByCardId(String cardId);

    // NEW: Lock the credit limit row for financial updates.
    // Must be called inside an active transaction.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c
            FROM CreditLimit c
            WHERE c.cardId = :cardId
            """)
    Optional<CreditLimit> findByCardIdForUpdate(
            @Param("cardId") String cardId
    );
}