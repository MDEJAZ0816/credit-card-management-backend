package com.application.ejaz.creditcard.paymentservice.repository;

import com.application.ejaz.creditcard.paymentservice.entity.PaymentIntent;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<PaymentIntent, String> {
    Optional<PaymentIntent> findByOwnerAndIdempotencyKey(String owner, String idempotencyKey);
    Optional<PaymentIntent> findByIdAndOwner(String id, String owner);
    Page<PaymentIntent> findByOwner(String owner, Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PaymentIntent p where p.id = :id and p.owner = :owner")
    Optional<PaymentIntent> findOwnedForUpdate(@Param("id") String id, @Param("owner") String owner);
}
