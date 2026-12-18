package com.application.ejaz.creditcard.authservice.DTO;

public record AuthResponse(

        String token,
        String message,
        String email,
        String role

) {
}
