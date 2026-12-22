package com.application.ejaz.creditcard.statementservice.repository;

import com.application.ejaz.creditcard.statementservice.entity.Statement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StatementRepository extends JpaRepository<Statement, String> {
    Optional<Statement> findByIdAndOwner(String id, String owner);
    Optional<Statement> findByOwnerAndIdempotencyKey(String owner, String idempotencyKey);
    Page<Statement> findByOwner(String owner, Pageable pageable);
    Page<Statement> findByOwnerAndCardId(String owner, String cardId, Pageable pageable);
}
