package com.application.ejaz.creditcard.rewardservice.repository;

import com.application.ejaz.creditcard.rewardservice.entity.RewardTransaction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RewardTransactionRepository
        extends JpaRepository<RewardTransaction, String> {

    // 1. Retrieve reward history for a customer
    List<RewardTransaction> findByCustomerEmailOrderByCreatedAtDesc(
            String customerEmail
    );

    // 2. Retrieve ledger entries for a reward account
    List<RewardTransaction> findByRewardAccountIdOrderByCreatedAtDesc(
            String rewardAccountId
    );

    // 3. Retrieve ledger entries by type
    List<RewardTransaction> findByCustomerEmailAndEntryTypeOrderByCreatedAtDesc(
            String customerEmail,
            String entryType
    );

    // 4. Find a specific reward event
    Optional<RewardTransaction>
    findBySourceTypeAndSourceReferenceAndEntryType(
            String sourceType,
            String sourceReference,
            String entryType
    );

    // 5. Check whether a reward event was already processed
    boolean existsBySourceTypeAndSourceReferenceAndEntryType(
            String sourceType,
            String sourceReference,
            String entryType
    );

    // 6. Find earned points whose expiry date has passed
    List<RewardTransaction>
    findByEntryTypeAndExpiresAtLessThanEqualOrderByExpiresAtAsc(
            String entryType,
            LocalDateTime cutoff
    );

    // 7. Retrieve all reward entries associated with a source
    List<RewardTransaction>
    findBySourceTypeAndSourceReferenceOrderByCreatedAtAsc(
            String sourceType,
            String sourceReference
    );
}
