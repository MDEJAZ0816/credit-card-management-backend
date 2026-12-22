package com.application.ejaz.creditcard.transactionservice.client;

import com.application.ejaz.creditcard.transactionservice.DTO.CardValidationResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class CardServiceClient {

    private final RestClient restClient;

    public CardServiceClient(
            @Value("${app.services.card.url}") String cardServiceUrl
    ) {
        this.restClient = RestClient.builder()
                .baseUrl(cardServiceUrl)
                .build();
    }

    public CardValidationResponse validateCard(
            String cardId,
            String customerJwt
    ) {

        if (cardId == null || cardId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Card ID is required"
            );
        }

        if (customerJwt == null || customerJwt.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer authentication is required"
            );
        }

        try {

            CardValidationResponse card = restClient.get()
                    .uri("/api/cards/{cardId}", cardId)
                    .headers(headers ->
                            headers.setBearerAuth(customerJwt)
                    )
                    .retrieve()
                    .body(CardValidationResponse.class);

            if (card == null || !cardId.equals(card.id())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Invalid response from Card Service"
                );
            }

            if (!card.isEligibleForTransaction()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Card is not active"
                );
            }

            return card;

        } catch (RestClientResponseException ex) {

            if (ex.getStatusCode().value() == 401) {
                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Card authentication failed"
                );
            }

            if (ex.getStatusCode().value() == 403) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Card access denied"
                );
            }

            if (ex.getStatusCode().value() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Card not found or does not belong to customer"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Card Service validation failed"
            );
        }
    }
}