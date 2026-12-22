package com.application.ejaz.creditcard.limitservice.DTO;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreditLimitRequest(

        @NotBlank(message = "Card ID is required")
        String cardId,

        @NotBlank(message = "Customer email is required")
        @Size(max = 100, message = "Customer email is too long")
        String customerEmail,

        @NotNull(message = "Credit limit is required")
        @DecimalMin(
                value = "1.00",
                message = "Credit limit must be at least 1.00"
        )
        @Digits(
                integer = 17,
                fraction = 2,
                message = "Credit limit must have at most 2 decimal places"
        )
        BigDecimal totalLimit

) {
}