package com.application.ejaz.creditcard.fraudservice.repository;

import com.application.ejaz.creditcard.fraudservice.entity.FraudCommand;
import org.springframework.data.repository.Repository;
import java.util.Optional;

public interface FraudCommandRepository extends Repository<FraudCommand, String> {
    Optional<FraudCommand> findByOwnerAndRequestKey(String owner, String requestKey);
    FraudCommand save(FraudCommand command);
}
