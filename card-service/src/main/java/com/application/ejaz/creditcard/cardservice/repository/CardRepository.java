package com.application.ejaz.creditcard.cardservice.repository;

import com.application.ejaz.creditcard.cardservice.entity.Card;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CardRepository extends JpaRepository<Card, String> {

    // Get all cards belonging to the authenticated customer
    List<Card> findByCustomerEmail(String customerEmail);

    // Get a specific card only if it belongs to the customer
    Optional<Card> findByIdAndCustomerEmail(
            String id,
            String customerEmail
    );

    // Check whether the customer has an active card
    boolean existsByCustomerEmailAndActiveTrue(String customerEmail);

    // Get cards based on lifecycle status
    List<Card> findByCustomerEmailAndStatus(
            String customerEmail,
            String status
    );
}