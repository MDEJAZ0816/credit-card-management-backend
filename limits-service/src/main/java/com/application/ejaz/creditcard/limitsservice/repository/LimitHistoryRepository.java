package com.application.ejaz.creditcard.limitsservice.repository;

import com.application.ejaz.creditcard.limitsservice.entity.LimitHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LimitHistoryRepository extends JpaRepository<LimitHistory, String> {
    Page<LimitHistory> findByAccountId(String accountId, Pageable pageable);
}
