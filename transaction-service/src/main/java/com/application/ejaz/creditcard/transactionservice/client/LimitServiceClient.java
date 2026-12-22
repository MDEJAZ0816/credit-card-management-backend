package com.application.ejaz.creditcard.transactionservice.client;

import com.application.ejaz.creditcard.transactionservice.dto.TransactionResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class LimitServiceClient {

    private final RestClient authClient;
    private final RestClient limitClient;
    private final String serviceCredential;

    public LimitServiceClient(
            @Value("${app.services.auth.url}") String authServiceUrl,
            @Value("${app.services.limit.url}") String limitServiceUrl,
            @Value("${app.service.transaction-credential}") String serviceCredential
    ) {

        this.authClient = RestClient.builder()
                .baseUrl(authServiceUrl)
                .build();

        this.limitClient = RestClient.builder()
                .baseUrl(limitServiceUrl)
                .build();

        this.serviceCredential = serviceCredential;
    }

    // Request a short-lived service JWT from Auth Service
    private String obtainServiceToken() {

        try {

            Map<String, Object> response = authClient.post()
                    .uri("/internal/auth/token")
                    .header("X-Service-Credential", serviceCredential)
                    .body(Map.of(
                            "serviceName", "transaction-service",
                            "audience", "limit-service",
                            "permission", "LIMIT_RESERVE"
                    ))
                    .retrieve()
                    .body(Map.class);

            if (response == null || response.get("accessToken") == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Auth Service did not return a service token"
                );
            }

            return response.get("accessToken").toString();

        } catch (RestClientResponseException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to authenticate internal service"
            );
        }
    }

    // Reserve credit for a pending purchase
    public void reserveCredit(
            String transactionId,
            String cardId,
            String customerEmail,
            BigDecimal amount
    ) {

        String serviceToken = obtainServiceToken();

        try {

            limitClient.post()
                    .uri("/internal/limits/reserve")
                    .headers(headers ->
                            headers.setBearerAuth(serviceToken)
                    )
                    .body(Map.of(
                            "transactionId", transactionId,
                            "cardId", cardId,
                            "customerEmail", customerEmail,
                            "amount", amount
                    ))
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientResponseException ex) {

            if (ex.getStatusCode().value() == 409) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Insufficient credit or reservation conflict"
                );
            }

            if (ex.getStatusCode().value() == 403) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Credit reservation denied"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Limit Service reservation failed"
            );
        }
    }
}