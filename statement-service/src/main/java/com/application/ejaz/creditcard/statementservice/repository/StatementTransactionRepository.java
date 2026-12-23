package com.application.ejaz.creditcard.statementservice.repository;

import com.application.ejaz.creditcard.statementservice.entity.StatementTransaction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StatementTransactionRepository
        extends JpaRepository<StatementTransaction, String> {

    // 1. Retrieve all transactions belonging to a statement
    List<StatementTransaction> findByStatementIdOrderByTransactionDateAsc(
            String statementId
    );

    // 2. Retrieve transactions belonging to a statement by entry type
    List<StatementTransaction> findByStatementIdAndEntryType(
            String statementId,
            String entryType
    );

    // 3. Find a specific transaction within a statement
    Optional<StatementTransaction> findByStatementIdAndTransactionId(
            String statementId,
            String transactionId
    );

    // 4. Prevent duplicate transaction entries in a statement
    boolean existsByStatementIdAndTransactionId(
            String statementId,
            String transactionId
    );

    // 5. Retrieve all transaction entries for a card
    List<StatementTransaction> findByCardIdOrderByTransactionDateDesc(
            String cardId
    );

    // 6. Retrieve all line items for a statement
    List<StatementTransaction> findByStatementId(
            String statementId
    );
}