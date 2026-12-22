package com.application.ejaz.creditcard.limitsservice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record InitializeLimitRequest(
        @NotNull UUID cardId,
        @NotNull @DecimalMin("0.01") @DecimalMax("1000000.00") @Digits(integer = 12, fraction = 2) BigDecimal creditLimit,
        @NotNull @DecimalMin("0.00") @DecimalMax("1000000.00") @Digits(integer = 12, fraction = 2) BigDecimal usedAmount) { }
