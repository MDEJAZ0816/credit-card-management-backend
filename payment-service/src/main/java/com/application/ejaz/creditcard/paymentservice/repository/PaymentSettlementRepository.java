package com.application.ejaz.creditcard.paymentservice.repository;

import com.application.ejaz.creditcard.paymentservice.entity.PaymentSettlement;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentSettlementRepository
        extends JpaRepository<PaymentSettlement, String> {

    // Find settlement by payment ID
    Optional<PaymentSettlement> findByPaymentId(String paymentId);

    // Find settlement by transaction ID
    Optional<PaymentSettlement> findByTransactionId(String transactionId);

    // Check whether a payment already has a settlement
    boolean existsByPaymentId(String paymentId);

    // Find settlements in a particular state
    List<PaymentSettlement> findByStatus(String status);

    // Find settlements that require reconciliation
    List<PaymentSettlement> findByStatusIn(List<String> statuses);
}