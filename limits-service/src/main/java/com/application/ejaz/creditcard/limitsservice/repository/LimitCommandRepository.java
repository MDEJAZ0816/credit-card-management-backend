package com.application.ejaz.creditcard.limitsservice.repository;

import com.application.ejaz.creditcard.limitsservice.entity.LimitCommand;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface LimitCommandRepository extends JpaRepository<LimitCommand, String> {
    Optional<LimitCommand> findByOwnerAndRequestKey(String owner, String requestKey);
}
