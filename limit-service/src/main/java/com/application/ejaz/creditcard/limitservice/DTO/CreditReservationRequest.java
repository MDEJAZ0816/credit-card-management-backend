package com.application.ejaz.creditcard.limitservice.DTO;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreditReservationRequest(

        @NotBlank(message = "Transaction ID is required")
        @Size(max = 36, message = "Transaction ID must not exceed 36 characters")
        String transactionId,

        @NotBlank(message = "Card ID is required")
        @Size(max = 36, message = "Card ID must not exceed 36 characters")
        String cardId,

        @NotBlank(message = "Customer email is required")
        @Size(max = 100, message = "Customer email must not exceed 100 characters")
        String customerEmail,

        @NotNull(message = "Amount is required")
        @DecimalMin(
                value = "0.01",
                message = "Amount must be greater than zero"
        )
        @Digits(
                integer = 17,
                fraction = 2,
                message = "Amount must have at most two decimal places"
        )
        BigDecimal amount

) {
}