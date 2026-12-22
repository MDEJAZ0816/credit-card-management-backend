package com.application.ejaz.creditcard.statementservice.dto;

import com.application.ejaz.creditcard.statementservice.entity.LineType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record SimulateStatementRequest(
        @NotNull UUID cardId,
        @NotNull LocalDate cycleStart,
        @NotNull LocalDate cycleEnd,
        @NotNull @Pattern(regexp = "USD") String currency,
        @NotNull @Digits(integer = 12, fraction = 2) BigDecimal openingBalance,
        @NotNull @Size(max = 100) List<@NotNull @Valid Line> lines) {
    public record Line(@NotNull LocalDate occurredOn, @NotNull LineType type,
                       @NotNull @Size(min = 1, max = 60) @Pattern(regexp = "[ -~]*\\S[ -~]*") String description,
                       @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount) { }
}
