package com.application.ejaz.creditcard.transactionservice.repository;

import com.application.ejaz.creditcard.transactionservice.entity.TransactionHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TransactionHistoryRepository extends JpaRepository<TransactionHistory, String> {
    List<TransactionHistory> findByTransactionIdOrderByOccurredAtAscIdAsc(String transactionId);
}
