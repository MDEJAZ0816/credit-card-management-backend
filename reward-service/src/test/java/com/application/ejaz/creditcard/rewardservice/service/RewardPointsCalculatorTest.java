package com.application.ejaz.creditcard.rewardservice.service;

import com.application.ejaz.creditcard.rewardservice.entity.RewardRule;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class RewardPointsCalculatorTest {

    private RewardPointsCalculator calculator;
    private RewardRule rule;

    @BeforeEach
    void setUp() {

        calculator = new RewardPointsCalculator();

        rule = new RewardRule();
        rule.setPointsPerUnit(1);
        rule.setAmountPerUnit(new BigDecimal("100.00"));
        rule.setMinimumTransactionAmount(
                new BigDecimal("500.00")
        );
    }

    @Test
    void shouldCalculatePointsForEligiblePurchase() {

        long points = calculator.calculatePoints(
                new BigDecimal("2000.00"),
                rule
        );

        assertEquals(20L, points);
    }

    @Test
    void shouldReturnZeroBelowMinimumAmount() {

        long points = calculator.calculatePoints(
                new BigDecimal("400.00"),
                rule
        );

        assertEquals(0L, points);
    }

    @Test
    void shouldRoundDownIncompleteUnits() {

        long points = calculator.calculatePoints(
                new BigDecimal("550.00"),
                rule
        );

        assertEquals(5L, points);
    }

    @Test
    void shouldApplyMaximumPointsCap() {

        rule.setMaximumPointsPerTransaction(10L);

        long points = calculator.calculatePoints(
                new BigDecimal("2000.00"),
                rule
        );

        assertEquals(10L, points);
    }

    @Test
    void shouldRejectInvalidAmountPerUnit() {

        rule.setAmountPerUnit(BigDecimal.ZERO);

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculatePoints(
                        new BigDecimal("2000.00"),
                        rule
                )
        );
    }

    @Test
    void shouldRejectZeroTransactionAmount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculatePoints(
                        BigDecimal.ZERO,
                        rule
                )
        );
    }

    @Test
    void shouldRejectOverflow() {

        rule.setPointsPerUnit(Long.MAX_VALUE);
        rule.setAmountPerUnit(BigDecimal.ONE);

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculatePoints(
                        new BigDecimal("2000.00"),
                        rule
                )
        );
    }
}