package com.application.ejaz.creditcard.rewardservice.repository;

import com.application.ejaz.creditcard.rewardservice.entity.RewardRule;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RewardRuleRepository
        extends JpaRepository<RewardRule, String> {

    // 1. Find a reward rule by its unique business code
    Optional<RewardRule> findByRuleCode(
            String ruleCode
    );

    // 2. Check whether a rule code already exists
    boolean existsByRuleCode(
            String ruleCode
    );

    // 3. Retrieve all active reward rules
    List<RewardRule> findByActiveTrueOrderByEffectiveFromDesc();

    // 4. Retrieve active rules for transaction type and currency
    List<RewardRule>
    findByTransactionTypeAndCurrencyAndActiveTrueOrderByEffectiveFromDesc(
            String transactionType,
            String currency
    );

    // 5. Retrieve currently effective reward rules
    List<RewardRule>
    findByTransactionTypeAndCurrencyAndActiveTrueAndEffectiveFromLessThanEqualAndEffectiveToGreaterThanOrderByEffectiveFromDesc(
            String transactionType,
            String currency,
            LocalDateTime effectiveFrom,
            LocalDateTime effectiveTo
    );

    // 6. Retrieve active rules without an expiry date
    List<RewardRule>
    findByTransactionTypeAndCurrencyAndActiveTrueAndEffectiveToIsNullOrderByEffectiveFromDesc(
            String transactionType,
            String currency
    );

    // 7. Retrieve all rules ordered by creation date
    List<RewardRule> findAllByOrderByCreatedAtDesc();
}