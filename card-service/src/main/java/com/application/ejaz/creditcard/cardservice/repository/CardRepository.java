package com.application.ejaz.creditcard.cardservice.repository;

import com.application.ejaz.creditcard.cardservice.entity.Card;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface CardRepository extends JpaRepository<Card, String> {
    Page<Card> findByOwner(String owner, Pageable pageable);
    Optional<Card> findByIdAndOwner(String id, String owner);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Card c where c.id = :id and c.owner = :owner")
    Optional<Card> findOwnedForUpdate(@Param("id") String id, @Param("owner") String owner);
}
