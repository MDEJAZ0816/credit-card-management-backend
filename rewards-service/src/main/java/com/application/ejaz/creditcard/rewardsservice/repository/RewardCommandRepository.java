package com.application.ejaz.creditcard.rewardsservice.repository;

import com.application.ejaz.creditcard.rewardsservice.entity.RewardCommand;
import org.springframework.data.repository.Repository;
import java.util.Optional;

public interface RewardCommandRepository extends Repository<RewardCommand, String> {
    Optional<RewardCommand> findByOwnerAndRequestKey(String owner, String requestKey);
    RewardCommand save(RewardCommand command);
}
