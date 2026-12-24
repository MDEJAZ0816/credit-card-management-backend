package com.application.ejaz.creditcard.rewardservice.service;

import com.application.ejaz.creditcard.rewardservice.entity.RewardRule;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class RewardPointsCalculator {

    public long calculatePoints(
            BigDecimal transactionAmount,
            RewardRule rule
    ) {

        if (transactionAmount == null) {
            throw new IllegalArgumentException(
                    "Transaction amount is required"
            );
        }

        if (rule == null) {
            throw new IllegalArgumentException(
                    "Reward rule is required"
            );
        }

        if (transactionAmount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Transaction amount must be positive"
            );
        }

        if (rule.getAmountPerUnit() == null
                || rule.getAmountPerUnit().signum() <= 0) {

            throw new IllegalArgumentException(
                    "Reward rule amount per unit must be positive"
            );
        }

        if (rule.getPointsPerUnit() <= 0) {
            throw new IllegalArgumentException(
                    "Reward rule points per unit must be positive"
            );
        }

        if (rule.getMinimumTransactionAmount() != null
                && transactionAmount.compareTo(
                rule.getMinimumTransactionAmount()
        ) < 0) {

            return 0L;
        }

        BigDecimal qualifyingUnits = transactionAmount.divide(
                rule.getAmountPerUnit(),
                0,
                RoundingMode.DOWN
        );

        BigDecimal calculatedPoints = qualifyingUnits.multiply(
                BigDecimal.valueOf(rule.getPointsPerUnit())
        );

        if (rule.getMaximumPointsPerTransaction() != null) {

            calculatedPoints = calculatedPoints.min(
                    BigDecimal.valueOf(
                            rule.getMaximumPointsPerTransaction()
                    )
            );
        }

        try {

            return calculatedPoints.longValueExact();

        } catch (ArithmeticException ex) {

            throw new IllegalArgumentException(
                    "Calculated reward points exceed supported range",
                    ex
            );
        }
    }
}