package com.application.ejaz.creditcard.rewardsservice.repository;

import com.application.ejaz.creditcard.rewardsservice.entity.RewardAllocation;
import org.springframework.data.repository.Repository;

public interface RewardAllocationRepository extends Repository<RewardAllocation, String> {
    RewardAllocation save(RewardAllocation allocation);
}
