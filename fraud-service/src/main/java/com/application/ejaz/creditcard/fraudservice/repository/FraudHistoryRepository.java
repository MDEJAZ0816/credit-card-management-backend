package com.application.ejaz.creditcard.fraudservice.repository;

import com.application.ejaz.creditcard.fraudservice.entity.FraudHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

public interface FraudHistoryRepository extends Repository<FraudHistory, String> {
    FraudHistory save(FraudHistory history);
    Page<FraudHistory> findByAlertId(String alertId, Pageable pageable);
}
