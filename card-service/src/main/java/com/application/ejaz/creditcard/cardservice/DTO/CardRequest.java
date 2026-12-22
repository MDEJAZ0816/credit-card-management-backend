package com.application.ejaz.creditcard.cardservice.DTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CardRequest(

        @NotNull(message = "Card type is required")
        @Pattern(
                regexp = "PHYSICAL|VIRTUAL",
                message = "Card type must be PHYSICAL or VIRTUAL"
        )
        String cardType

) {
}