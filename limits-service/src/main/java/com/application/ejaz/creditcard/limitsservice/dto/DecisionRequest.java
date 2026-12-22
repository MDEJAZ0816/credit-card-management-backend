package com.application.ejaz.creditcard.limitsservice.dto;

import jakarta.validation.constraints.NotNull;

public record DecisionRequest(@NotNull Decision decision) {
    public enum Decision { APPROVE, DECLINE }
}
