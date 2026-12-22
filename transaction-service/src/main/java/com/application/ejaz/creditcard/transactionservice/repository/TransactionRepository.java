package com.application.ejaz.creditcard.transactionservice.repository;

import com.application.ejaz.creditcard.transactionservice.entity.CardTransaction;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<CardTransaction, String>, JpaSpecificationExecutor<CardTransaction> {
    Optional<CardTransaction> findByIdAndOwner(String id, String owner);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from CardTransaction t where t.id = :id and t.owner = :owner")
    Optional<CardTransaction> findOwnedForUpdate(@Param("id") String id, @Param("owner") String owner);
}
