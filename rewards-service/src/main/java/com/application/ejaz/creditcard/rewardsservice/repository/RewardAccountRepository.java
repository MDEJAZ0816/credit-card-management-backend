package com.application.ejaz.creditcard.rewardsservice.repository;

import com.application.ejaz.creditcard.rewardsservice.entity.RewardAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface RewardAccountRepository extends JpaRepository<RewardAccount, String> {
    Optional<RewardAccount> findByCardIdAndOwner(String cardId, String owner);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from RewardAccount a where a.cardId = :cardId and a.owner = :owner")
    Optional<RewardAccount> lockOwned(@Param("cardId") String cardId, @Param("owner") String owner);
}
