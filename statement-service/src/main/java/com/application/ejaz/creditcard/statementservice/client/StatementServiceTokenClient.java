package com.application.ejaz.creditcard.statementservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Component
public class StatementServiceTokenClient {

    private final RestClient restClient;
    private final String serviceCredential;

    public StatementServiceTokenClient(
            @Value("${app.services.auth.url}") String authServiceUrl,
            @Value("${app.service.statement-credential}") String serviceCredential
    ) {
        this.restClient = RestClient.builder()
                .baseUrl(authServiceUrl)
                .build();

        this.serviceCredential = serviceCredential;
    }

    // Existing Card Service JWT
    public String getCardStatementReadToken() {
        return requestServiceToken(
                "card-service",
                "CARD_STATEMENT_READ"
        );
    }

    // New Transaction Service JWT
    public String getTransactionStatementReadToken() {
        return requestServiceToken(
                "transaction-service",
                "TRANSACTION_STATEMENT_READ"
        );
    }

    // Reusable internal service token generation
    private String requestServiceToken(
            String audience,
            String permission
    ) {

        Map<String, String> requestBody = Map.of(
                "serviceName", "statement-service",
                "audience", audience,
                "permission", permission
        );

        try {
            ServiceTokenResponse response = restClient.post()
                    .uri("/internal/auth/token")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(
                            "X-Service-Credential",
                            serviceCredential
                    )
                    .body(requestBody)
                    .retrieve()
                    .body(ServiceTokenResponse.class);

            if (response == null
                    || response.accessToken() == null
                    || response.accessToken().isBlank()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Auth Service returned an invalid service token"
                );
            }

            return response.accessToken();

        } catch (RestClientException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to obtain service JWT from Auth Service",
                    ex
            );
        }
    }

    private record ServiceTokenResponse(
            String accessToken,
            String tokenType,
            Long expiresIn
    ) {
    }
}