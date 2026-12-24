package com.application.ejaz.creditcard.rewardservice.DTO;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RewardRuleRequest(

        @NotBlank(message = "Rule code is required")
        @Size(max = 50, message = "Rule code cannot exceed 50 characters")
        @Pattern(
                regexp = "^[A-Z0-9_]+$",
                message = "Rule code must contain uppercase letters, numbers or underscores"
        )
        String ruleCode,

        @NotBlank(message = "Rule name is required")
        @Size(max = 150, message = "Rule name cannot exceed 150 characters")
        String name,

        @Size(max = 255, message = "Description cannot exceed 255 characters")
        String description,

        @NotBlank(message = "Transaction type is required")
        @Pattern(
                regexp = "PURCHASE",
                message = "Only PURCHASE transactions are currently supported"
        )
        String transactionType,

        @NotBlank(message = "Currency is required")
        @Pattern(
                regexp = "INR",
                message = "Only INR is currently supported"
        )
        String currency,

        @Min(value = 1, message = "Points per unit must be positive")
        long pointsPerUnit,

        @NotNull(message = "Amount per unit is required")
        @DecimalMin(
                value = "0.01",
                message = "Amount per unit must be greater than zero"
        )
        @Digits(
                integer = 17,
                fraction = 2,
                message = "Amount per unit must have at most two decimal places"
        )
        BigDecimal amountPerUnit,

        @NotNull(message = "Minimum transaction amount is required")
        @DecimalMin(
                value = "0.00",
                message = "Minimum transaction amount cannot be negative"
        )
        @Digits(
                integer = 17,
                fraction = 2,
                message = "Minimum transaction amount must have at most two decimal places"
        )
        BigDecimal minimumTransactionAmount,

        @Min(value = 1, message = "Maximum points must be positive")
        Long maximumPointsPerTransaction,

        @Min(value = 1, message = "Expiry days must be positive")
        @Max(value = 3650, message = "Expiry days cannot exceed 3650")
        Integer expiryDays,

        @NotNull(message = "Effective start date is required")
        LocalDateTime effectiveFrom,

        LocalDateTime effectiveTo,

        boolean active

) {
}