package com.application.ejaz.creditcard.limitsservice.repository;

import com.application.ejaz.creditcard.limitsservice.entity.LimitAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface LimitAccountRepository extends JpaRepository<LimitAccount, String> {
    Optional<LimitAccount> findByCardIdAndOwner(String cardId, String owner);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from LimitAccount a where a.cardId = :cardId and a.owner = :owner")
    Optional<LimitAccount> lockOwnedCard(@Param("cardId") String cardId, @Param("owner") String owner);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from LimitAccount a where a.id = :id and a.owner = :owner")
    Optional<LimitAccount> lockOwnedAccount(@Param("id") String id, @Param("owner") String owner);
}
