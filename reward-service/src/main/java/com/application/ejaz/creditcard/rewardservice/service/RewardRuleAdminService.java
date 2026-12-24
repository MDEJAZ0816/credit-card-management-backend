package com.application.ejaz.creditcard.rewardservice.service;

import com.application.ejaz.creditcard.rewardservice.DTO.RewardRuleRequest;
import com.application.ejaz.creditcard.rewardservice.DTO.RewardRuleResponse;
import com.application.ejaz.creditcard.rewardservice.entity.RewardRule;
import com.application.ejaz.creditcard.rewardservice.repository.RewardRuleRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RewardRuleAdminService {

    private final RewardRuleRepository ruleRepository;

    public RewardRuleAdminService(
            RewardRuleRepository ruleRepository
    ) {
        this.ruleRepository = ruleRepository;
    }

    // ==========================================
    // CREATE REWARD RULE
    // ==========================================

    @Transactional
    public RewardRuleResponse createRule(
            RewardRuleRequest request
    ) {

        if (ruleRepository.existsByRuleCode(request.ruleCode())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Reward rule code already exists"
            );
        }

        validateEffectiveDates(
                request.effectiveFrom(),
                request.effectiveTo()
        );

        if (request.active()) {
            validateNoOverlappingActiveRules(request);
        }

        RewardRule rule = new RewardRule();

        rule.setRuleCode(request.ruleCode());
        rule.setName(request.name());
        rule.setDescription(request.description());
        rule.setTransactionType(request.transactionType());
        rule.setCurrency(request.currency());
        rule.setPointsPerUnit(request.pointsPerUnit());
        rule.setAmountPerUnit(request.amountPerUnit());
        rule.setMinimumTransactionAmount(
                request.minimumTransactionAmount()
        );
        rule.setMaximumPointsPerTransaction(
                request.maximumPointsPerTransaction()
        );
        rule.setExpiryDays(request.expiryDays());
        rule.setEffectiveFrom(request.effectiveFrom());
        rule.setEffectiveTo(request.effectiveTo());
        rule.setActive(request.active());

        RewardRule savedRule = ruleRepository.save(rule);

        return RewardRuleResponse.from(savedRule);
    }

    // ==========================================
    // LIST REWARD RULES
    // ==========================================

    @Transactional(readOnly = true)
    public List<RewardRuleResponse> getAllRules() {

        return ruleRepository
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(RewardRuleResponse::from)
                .toList();
    }

    // ==========================================
    // VALIDATE EFFECTIVE DATES
    // ==========================================

    private void validateEffectiveDates(
            LocalDateTime effectiveFrom,
            LocalDateTime effectiveTo
    ) {

        if (effectiveFrom == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Effective start date is required"
            );
        }

        if (effectiveTo != null
                && !effectiveTo.isAfter(effectiveFrom)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Effective end date must be after start date"
            );
        }
    }

    // ==========================================
    // PREVENT OVERLAPPING ACTIVE RULES
    // ==========================================

    private void validateNoOverlappingActiveRules(
            RewardRuleRequest request
    ) {

        List<RewardRule> activeRules =
                ruleRepository
                        .findByTransactionTypeAndCurrencyAndActiveTrueOrderByEffectiveFromDesc(
                                request.transactionType(),
                                request.currency()
                        );

        for (RewardRule existing : activeRules) {

            boolean existingStartsBeforeNewEnds =
                    request.effectiveTo() == null
                            || existing.getEffectiveFrom()
                            .isBefore(request.effectiveTo());

            boolean newStartsBeforeExistingEnds =
                    existing.getEffectiveTo() == null
                            || request.effectiveFrom()
                            .isBefore(existing.getEffectiveTo());

            if (existingStartsBeforeNewEnds
                    && newStartsBeforeExistingEnds) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Active reward rule overlaps with an existing rule"
                );
            }
        }
    }
}