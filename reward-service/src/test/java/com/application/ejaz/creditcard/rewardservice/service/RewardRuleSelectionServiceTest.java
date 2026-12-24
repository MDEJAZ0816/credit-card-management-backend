package com.application.ejaz.creditcard.rewardservice.service;

import com.application.ejaz.creditcard.rewardservice.entity.RewardRule;
import com.application.ejaz.creditcard.rewardservice.repository.RewardRuleRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RewardRuleSelectionServiceTest {

    private RewardRuleRepository repository;
    private RewardRuleSelectionService service;

    private final LocalDateTime evaluationTime =
            LocalDateTime.of(2026, 12, 23, 10, 0);

    @BeforeEach
    void setUp() {

        repository = mock(RewardRuleRepository.class);

        service = new RewardRuleSelectionService(repository);
    }

    private RewardRule createRule(
            LocalDateTime from,
            LocalDateTime to
    ) {

        RewardRule rule = new RewardRule();

        rule.setRuleCode("STANDARD_PURCHASE");
        rule.setTransactionType("PURCHASE");
        rule.setCurrency("INR");
        rule.setActive(true);
        rule.setEffectiveFrom(from);
        rule.setEffectiveTo(to);

        return rule;
    }

    @Test
    void shouldSelectApplicableRule() {

        RewardRule rule = createRule(
                evaluationTime.minusDays(1),
                evaluationTime.plusDays(1)
        );

        when(repository
                .findByTransactionTypeAndCurrencyAndActiveTrueOrderByEffectiveFromDesc(
                        "PURCHASE",
                        "INR"
                ))
                .thenReturn(List.of(rule));

        Optional<RewardRule> result =
                service.findApplicableRule(
                        "PURCHASE",
                        "INR",
                        evaluationTime
                );

        assertTrue(result.isPresent());
        assertEquals(
                "STANDARD_PURCHASE",
                result.get().getRuleCode()
        );
    }

    @Test
    void shouldSupportOpenEndedRule() {

        RewardRule rule = createRule(
                evaluationTime.minusDays(1),
                null
        );

        when(repository
                .findByTransactionTypeAndCurrencyAndActiveTrueOrderByEffectiveFromDesc(
                        "PURCHASE",
                        "INR"
                ))
                .thenReturn(List.of(rule));

        assertTrue(
                service.findApplicableRule(
                        "PURCHASE",
                        "INR",
                        evaluationTime
                ).isPresent()
        );
    }

    @Test
    void shouldRejectFutureRule() {

        RewardRule rule = createRule(
                evaluationTime.plusDays(1),
                null
        );

        when(repository
                .findByTransactionTypeAndCurrencyAndActiveTrueOrderByEffectiveFromDesc(
                        "PURCHASE",
                        "INR"
                ))
                .thenReturn(List.of(rule));

        assertTrue(
                service.findApplicableRule(
                        "PURCHASE",
                        "INR",
                        evaluationTime
                ).isEmpty()
        );
    }

    @Test
    void shouldRejectExpiredRule() {

        RewardRule rule = createRule(
                evaluationTime.minusDays(2),
                evaluationTime.minusDays(1)
        );

        when(repository
                .findByTransactionTypeAndCurrencyAndActiveTrueOrderByEffectiveFromDesc(
                        "PURCHASE",
                        "INR"
                ))
                .thenReturn(List.of(rule));

        assertTrue(
                service.findApplicableRule(
                        "PURCHASE",
                        "INR",
                        evaluationTime
                ).isEmpty()
        );
    }

    @Test
    void shouldRejectOverlappingRules() {

        RewardRule first = createRule(
                evaluationTime.minusDays(2),
                evaluationTime.plusDays(2)
        );

        RewardRule second = createRule(
                evaluationTime.minusDays(1),
                null
        );

        when(repository
                .findByTransactionTypeAndCurrencyAndActiveTrueOrderByEffectiveFromDesc(
                        "PURCHASE",
                        "INR"
                ))
                .thenReturn(List.of(first, second));

        assertThrows(
                IllegalStateException.class,
                () -> service.findApplicableRule(
                        "PURCHASE",
                        "INR",
                        evaluationTime
                )
        );
    }

    @Test
    void shouldReturnEmptyWhenNoRulesExist() {

        when(repository
                .findByTransactionTypeAndCurrencyAndActiveTrueOrderByEffectiveFromDesc(
                        "PURCHASE",
                        "INR"
                ))
                .thenReturn(List.of());

        assertTrue(
                service.findApplicableRule(
                        "PURCHASE",
                        "INR",
                        evaluationTime
                ).isEmpty()
        );
    }

    @Test
    void shouldRejectMissingEvaluationTime() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.findApplicableRule(
                        "PURCHASE",
                        "INR",
                        null
                )
        );
    }
}