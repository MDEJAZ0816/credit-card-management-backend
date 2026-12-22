package com.application.ejaz.creditcard.authservice.DTO;

import jakarta.validation.constraints.NotBlank;

public record ServiceTokenRequest(

        @NotBlank(message = "Service name is required")
        String serviceName,

        @NotBlank(message = "Audience is required")
        String audience,

        @NotBlank(message = "Permission is required")
        String permission

) {
}