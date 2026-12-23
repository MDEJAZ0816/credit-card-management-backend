package com.application.ejaz.creditcard.statementservice.client;

import com.application.ejaz.creditcard.statementservice.DTO.CardStatementVerificationResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class CardStatementVerificationClient {

    private final RestClient restClient;
    private final StatementServiceTokenClient tokenClient;

    public CardStatementVerificationClient(
            @Value("${app.services.card.url}")
            String cardServiceUrl,

            StatementServiceTokenClient tokenClient
    ) {

        this.restClient = RestClient.builder()
                .baseUrl(cardServiceUrl)
                .build();

        this.tokenClient = tokenClient;
    }

    public CardStatementVerificationResponse verifyCard(
            String cardId
    ) {

        if (cardId == null || cardId.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Card ID is required"
            );
        }

        String serviceToken =
                tokenClient.getCardStatementReadToken();

        try {

            CardStatementVerificationResponse response =
                    restClient.get()
                            .uri(
                                    "/internal/cards/{cardId}/statement-verification",
                                    cardId
                            )
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    "Bearer " + serviceToken
                            )
                            .retrieve()
                            .body(CardStatementVerificationResponse.class);

            if (response == null
                    || response.cardId() == null
                    || !cardId.equals(response.cardId())
                    || response.customerEmail() == null
                    || response.customerEmail().isBlank()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Card Service returned invalid verification details"
                );
            }

            return response;

        } catch (HttpClientErrorException.NotFound ex) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Card not found",
                    ex
            );

        } catch (HttpClientErrorException.Unauthorized ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Card Service rejected internal authentication",
                    ex
            );

        } catch (HttpClientErrorException.Forbidden ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Card Service rejected internal authorization",
                    ex
            );

        } catch (RestClientException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to verify card through Card Service",
                    ex
            );
        }
    }
}