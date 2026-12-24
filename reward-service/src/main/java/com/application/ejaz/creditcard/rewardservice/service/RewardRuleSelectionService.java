package com.application.ejaz.creditcard.rewardservice.service;

import com.application.ejaz.creditcard.rewardservice.entity.RewardRule;
import com.application.ejaz.creditcard.rewardservice.repository.RewardRuleRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class RewardRuleSelectionService {

    private final RewardRuleRepository rewardRuleRepository;

    public RewardRuleSelectionService(
            RewardRuleRepository rewardRuleRepository
    ) {
        this.rewardRuleRepository = rewardRuleRepository;
    }

    @Transactional(readOnly = true)
    public Optional<RewardRule> findApplicableRule(
            String transactionType,
            String currency,
            LocalDateTime evaluationTime
    ) {

        if (transactionType == null || transactionType.isBlank()) {
            throw new IllegalArgumentException(
                    "Transaction type is required"
            );
        }

        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException(
                    "Currency is required"
            );
        }

        if (evaluationTime == null) {
            throw new IllegalArgumentException(
                    "Reward rule evaluation time is required"
            );
        }

        List<RewardRule> matchingRules =
                rewardRuleRepository
                        .findByTransactionTypeAndCurrencyAndActiveTrueOrderByEffectiveFromDesc(
                                transactionType,
                                currency
                        );

        List<RewardRule> applicableRules = matchingRules.stream()

                .filter(rule ->
                        rule.getEffectiveFrom() != null
                                && !rule.getEffectiveFrom()
                                .isAfter(evaluationTime)
                )

                .filter(rule ->
                        rule.getEffectiveTo() == null
                                || rule.getEffectiveTo()
                                .isAfter(evaluationTime)
                )

                .toList();

        if (applicableRules.size() > 1) {

            throw new IllegalStateException(
                    "Multiple active reward rules overlap for "
                            + transactionType
                            + " / "
                            + currency
            );
        }

        if (applicableRules.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(applicableRules.get(0));
    }
}