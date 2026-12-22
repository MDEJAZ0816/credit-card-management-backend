package com.application.ejaz.creditcard.limitservice.repository;

import com.application.ejaz.creditcard.limitservice.entity.CreditLimit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CreditLimitRepository extends JpaRepository<CreditLimit, String> {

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
}
