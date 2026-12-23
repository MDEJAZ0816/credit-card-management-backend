package com.application.ejaz.creditcard.statementservice.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record StatementGenerationRequest(

        @NotBlank(message = "Card ID is required")
        String cardId,

        @NotNull(message = "Cycle start date is required")
        LocalDate cycleStartDate,

        @NotNull(message = "Cycle end date is required")
        LocalDate cycleEndDate

) {
}