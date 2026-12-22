package com.application.ejaz.creditcard.limitsservice.dto;

import com.application.ejaz.creditcard.limitsservice.entity.RequestType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record CreateLimitRequest(
        @NotNull UUID cardId,
        @NotNull @DecimalMin("0.01") @DecimalMax("1000000.00") @Digits(integer = 12, fraction = 2) BigDecimal requestedLimit,
        @NotNull RequestType type,
        @Min(1) @Max(30) Integer durationDays,
        @NotBlank @Size(max = 120) String reason) { }
