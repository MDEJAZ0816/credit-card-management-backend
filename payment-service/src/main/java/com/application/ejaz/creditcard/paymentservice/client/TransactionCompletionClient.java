package com.application.ejaz.creditcard.paymentservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Component
public class TransactionCompletionClient {

    private final RestClient authClient;
    private final RestClient transactionClient;
    private final String paymentServiceCredential;

    public TransactionCompletionClient(
            @Value("${app.services.auth.url}") String authServiceUrl,
            @Value("${app.services.transaction.url}") String transactionServiceUrl,
            @Value("${app.service.payment-credential}") String paymentServiceCredential
    ) {

        this.authClient = RestClient.builder()
                .baseUrl(authServiceUrl)
                .build();

        this.transactionClient = RestClient.builder()
                .baseUrl(transactionServiceUrl)
                .build();

        this.paymentServiceCredential = paymentServiceCredential;
    }

    // Obtain a dedicated service JWT for transaction completion
    private String obtainCompletionToken() {

        try {

            Map<?, ?> response = authClient.post()
                    .uri("/internal/auth/token")
                    .header(
                            "X-Service-Credential",
                            paymentServiceCredential
                    )
                    .body(Map.of(
                            "serviceName", "payment-service",
                            "audience", "transaction-service",
                            "permission", "TRANSACTION_COMPLETE"
                    ))
                    .retrieve()
                    .body(Map.class);

            if (response == null
                    || !(response.get("accessToken") instanceof String token)
                    || token.isBlank()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Auth Service returned an invalid transaction completion token"
                );
            }

            return token;

        } catch (RestClientResponseException | ResourceAccessException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to obtain transaction completion authorization",
                    ex
            );
        }
    }

    // Complete an existing transaction after payment success
    public void completeTransaction(String transactionId) {

        if (transactionId == null || transactionId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction ID is required"
            );
        }

        String serviceToken = obtainCompletionToken();

        try {

            transactionClient.post()
                    .uri(
                            "/internal/transactions/{transactionId}/complete",
                            transactionId
                    )
                    .headers(headers ->
                            headers.setBearerAuth(serviceToken)
                    )
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientResponseException ex) {

            int status = ex.getStatusCode().value();

            if (status == 404) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Transaction not found",
                        ex
                );
            }

            if (status == 409) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Transaction cannot be completed",
                        ex
                );
            }

            if (status == 401 || status == 403) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Transaction completion authorization failed",
                        ex
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Transaction completion request failed",
                    ex
            );

        } catch (ResourceAccessException ex) {

            // The request may have reached Transaction Service.
            // Do not assume the transaction remained PENDING.
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Transaction completion outcome is uncertain; reconciliation required",
                    ex
            );
        }
    }
}