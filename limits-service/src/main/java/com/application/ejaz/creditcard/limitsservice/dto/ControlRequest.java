package com.application.ejaz.creditcard.limitsservice.dto;

import jakarta.validation.constraints.NotNull;

public record ControlRequest(@NotNull Boolean enabled) { }
