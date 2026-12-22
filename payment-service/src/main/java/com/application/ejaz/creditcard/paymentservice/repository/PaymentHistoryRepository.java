package com.application.ejaz.creditcard.paymentservice.repository;

import com.application.ejaz.creditcard.paymentservice.entity.PaymentHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaymentHistoryRepository extends JpaRepository<PaymentHistory, String> {
    List<PaymentHistory> findByPaymentIdOrderByOccurredAtAscIdAsc(String paymentId);
}
