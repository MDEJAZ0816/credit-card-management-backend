package com.application.ejaz.creditcard.paymentservice.dto;

import com.application.ejaz.creditcard.paymentservice.entity.SimulationScenario;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.util.UUID;

public record SimulatePaymentRequest(
        @NotNull UUID cardId,
        @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount,
        @NotNull @Pattern(regexp = "USD") String currency,
        @NotNull SimulationScenario scenario) { }
