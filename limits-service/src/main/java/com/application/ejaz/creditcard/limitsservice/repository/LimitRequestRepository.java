package com.application.ejaz.creditcard.limitsservice.repository;

import com.application.ejaz.creditcard.limitsservice.entity.LimitRequest;
import com.application.ejaz.creditcard.limitsservice.entity.RequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface LimitRequestRepository extends JpaRepository<LimitRequest, String> {
    Optional<LimitRequest> findByIdAndOwner(String id, String owner);
    Page<LimitRequest> findByOwner(String owner, Pageable pageable);
    @Query("select r.accountId from LimitRequest r where r.id = :id and r.owner = :owner")
    Optional<String> findOwnedAccountId(@Param("id") String id, @Param("owner") String owner);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from LimitRequest r where r.accountId = :accountId and r.status = :status")
    Optional<LimitRequest> lockByAccountAndStatus(@Param("accountId") String accountId, @Param("status") RequestStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from LimitRequest r where r.id = :id and r.owner = :owner")
    Optional<LimitRequest> lockOwned(@Param("id") String id, @Param("owner") String owner);
}
