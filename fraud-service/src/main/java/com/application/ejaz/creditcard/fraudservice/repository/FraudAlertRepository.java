package com.application.ejaz.creditcard.fraudservice.repository;

import com.application.ejaz.creditcard.fraudservice.entity.FraudAlert;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, String> {
    Page<FraudAlert> findByOwner(String owner, Pageable pageable);
    Optional<FraudAlert> findByIdAndOwner(String id, String owner);
    boolean existsByTransactionId(String transactionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from FraudAlert a where a.id = :id and a.owner = :owner")
    Optional<FraudAlert> lockOwned(@Param("id") String id, @Param("owner") String owner);
}
