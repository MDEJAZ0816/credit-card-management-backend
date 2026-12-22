package com.application.ejaz.creditcard.transactionservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TransactionRequest(

        @NotBlank(message = "Card ID is required")
        String cardId,

        @NotNull(message = "Amount is required")
        @DecimalMin(
                value = "0.01",
                message = "Amount must be greater than zero"
        )
        @Digits(
                integer = 17,
                fraction = 2,
                message = "Amount must have at most 2 decimal places"
        )
        BigDecimal amount,

        @NotBlank(message = "Merchant name is required")
        @Size(max = 150, message = "Merchant name is too long")
        String merchantName,

        @NotBlank(message = "Idempotency key is required")
        @Size(
                max = 100,
                message = "Idempotency key must not exceed 100 characters"
        )
        String idempotencyKey

) {
}