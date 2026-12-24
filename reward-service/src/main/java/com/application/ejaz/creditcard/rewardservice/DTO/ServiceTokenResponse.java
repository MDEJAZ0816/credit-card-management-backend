package com.application.ejaz.creditcard.rewardservice.DTO;

public record ServiceTokenResponse(

        String tokenType,
        long expiresIn,
        String accessToken

) {

    public String authorizationHeader() {

        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalStateException(
                    "Auth Service returned an empty access token"
            );
        }

        if (!"Bearer".equalsIgnoreCase(tokenType)) {
            throw new IllegalStateException(
                    "Auth Service returned an unsupported token type"
            );
        }

        return "Bearer " + accessToken;
    }
}
