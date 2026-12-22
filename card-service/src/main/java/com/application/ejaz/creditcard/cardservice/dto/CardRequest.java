package com.application.ejaz.creditcard.cardservice.dto;

import com.application.ejaz.creditcard.cardservice.entity.CardType;
import jakarta.validation.constraints.NotNull;

public record CardRequest(@NotNull CardType type) { }
