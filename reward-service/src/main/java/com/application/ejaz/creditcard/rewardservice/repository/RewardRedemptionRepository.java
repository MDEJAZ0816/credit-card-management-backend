package com.application.ejaz.creditcard.rewardservice.repository;

import com.application.ejaz.creditcard.rewardservice.entity.RewardRedemption;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RewardRedemptionRepository
        extends JpaRepository<RewardRedemption, String> {

    // 1. Retrieve all redemptions belonging to a customer
    List<RewardRedemption> findByCustomerEmailOrderByCreatedAtDesc(
            String customerEmail
    );

    // 2. Retrieve redemptions for a specific reward account
    List<RewardRedemption> findByRewardAccountIdOrderByCreatedAtDesc(
            String rewardAccountId
    );

    // 3. Find an existing redemption using its idempotency key
    Optional<RewardRedemption> findByCustomerEmailAndIdempotencyKey(
            String customerEmail,
            String idempotencyKey
    );

    // 4. Check whether an idempotency key has already been used
    boolean existsByCustomerEmailAndIdempotencyKey(
            String customerEmail,
            String idempotencyKey
    );

    // 5. Retrieve a redemption only if it belongs to the customer
    Optional<RewardRedemption> findByIdAndCustomerEmail(
            String id,
            String customerEmail
    );

    // 6. Retrieve customer redemptions by status
    List<RewardRedemption> findByCustomerEmailAndStatusOrderByCreatedAtDesc(
            String customerEmail,
            String status
    );

    // 7. Retrieve redemptions awaiting fulfillment
    List<RewardRedemption> findByStatusOrderByCreatedAtAsc(
            String status
    );

    // 8. Find redemption by fulfillment reference
    Optional<RewardRedemption> findByFulfillmentReference(
            String fulfillmentReference
    );
}