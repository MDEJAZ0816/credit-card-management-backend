package com.application.ejaz.creditcard.fraudservice.repository;

import com.application.ejaz.creditcard.fraudservice.entity.FraudCase;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface FraudCaseRepository extends JpaRepository<FraudCase, String> {
    Optional<FraudCase> findByAlertIdAndOwner(String alertId, String owner);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from FraudCase c where c.id = :id and c.owner = :owner")
    Optional<FraudCase> lockOwned(@Param("id") String id, @Param("owner") String owner);
}
