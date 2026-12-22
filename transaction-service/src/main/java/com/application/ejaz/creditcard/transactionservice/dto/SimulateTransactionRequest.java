package com.application.ejaz.creditcard.transactionservice.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record SimulateTransactionRequest(
        @NotBlank @Pattern(regexp = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}") String cardId,
        @NotBlank @Size(max = 100) @Pattern(regexp = "[\\p{L}\\p{N} .,&'_-]+") String merchant,
        @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount,
        @NotBlank @Pattern(regexp = "INR|USD|EUR") String currency) { }
