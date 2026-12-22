package com.application.ejaz.creditcard.cardservice.repository;

import com.application.ejaz.creditcard.cardservice.entity.CardCommand;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CardCommandRepository extends JpaRepository<CardCommand, String> {
    Optional<CardCommand> findByOwnerAndRequestKey(String owner, String requestKey);
}
