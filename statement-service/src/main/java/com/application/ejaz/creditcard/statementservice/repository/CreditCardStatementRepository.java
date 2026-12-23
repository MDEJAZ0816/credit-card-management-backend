package com.application.ejaz.creditcard.statementservice.repository;

import com.application.ejaz.creditcard.statementservice.entity.CreditCardStatement;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CreditCardStatementRepository
        extends JpaRepository<CreditCardStatement, String> {

    // 1. Retrieve all statements belonging to a customer
    List<CreditCardStatement> findByCustomerEmailOrderByStatementDateDesc(
            String customerEmail
    );

    // 2. Retrieve statements for a specific card owned by the customer
    List<CreditCardStatement>
    findByCardIdAndCustomerEmailOrderByStatementDateDesc(
            String cardId,
            String customerEmail
    );

    // 3. Retrieve a statement only if it belongs to the customer
    Optional<CreditCardStatement> findByIdAndCustomerEmail(
            String id,
            String customerEmail
    );

    // 4. Find an existing statement for the same billing cycle
    Optional<CreditCardStatement>
    findByCardIdAndCycleStartDateAndCycleEndDate(
            String cardId,
            LocalDate cycleStartDate,
            LocalDate cycleEndDate
    );

    // 5. Check whether a billing-cycle statement already exists
    boolean existsByCardIdAndCycleStartDateAndCycleEndDate(
            String cardId,
            LocalDate cycleStartDate,
            LocalDate cycleEndDate
    );

    // 6. Retrieve the latest statement before a given billing cycle
    Optional<CreditCardStatement>
    findFirstByCardIdAndCycleEndDateBeforeOrderByCycleEndDateDesc(
            String cardId,
            LocalDate cycleStartDate
    );

    // 7. Retrieve statements by status for a customer
    List<CreditCardStatement> findByCustomerEmailAndStatus(
            String customerEmail,
            String status
    );
}