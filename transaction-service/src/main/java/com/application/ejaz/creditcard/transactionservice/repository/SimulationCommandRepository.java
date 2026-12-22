package com.application.ejaz.creditcard.transactionservice.repository;

import com.application.ejaz.creditcard.transactionservice.entity.SimulationCommand;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SimulationCommandRepository extends JpaRepository<SimulationCommand, String> {
    Optional<SimulationCommand> findByOwnerAndRequestKey(String owner, String requestKey);
}
