package com.application.ejaz.creditcard.rewardservice.client;

import com.application.ejaz.creditcard.rewardservice.DTO.ServiceTokenResponse;
import com.application.ejaz.creditcard.rewardservice.DTO.TransactionVerificationResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class TransactionServiceClient {

    private final RestClient restClient;
    private final AuthServiceClient authServiceClient;

    public TransactionServiceClient(
            RestClient.Builder restClientBuilder,
            AuthServiceClient authServiceClient,

            @Value("${app.clients.transaction-service-url}")
            String transactionServiceUrl
    ) {

        this.restClient = restClientBuilder
                .baseUrl(transactionServiceUrl)
                .build();

        this.authServiceClient = authServiceClient;
    }

    public TransactionVerificationResponse verifyTransaction(
            String transactionId
    ) {

        if (transactionId == null || transactionId.isBlank()) {
            throw new IllegalArgumentException(
                    "Transaction ID is required"
            );
        }

        // Obtain a fresh service JWT from Auth Service
        ServiceTokenResponse token =
                authServiceClient.getTransactionRewardReadToken();

        try {

            TransactionVerificationResponse response = restClient
                    .get()
                    .uri(
                            "/internal/transactions/{transactionId}/reward-verification",
                            transactionId
                    )
                    .header(
                            "Authorization",
                            token.authorizationHeader()
                    )
                    .retrieve()
                    .body(TransactionVerificationResponse.class);

            if (response == null) {
                throw new IllegalStateException(
                        "Transaction Service returned an empty response"
                );
            }

            return response;

        } catch (RestClientException ex) {

            throw new IllegalStateException(
                    "Unable to verify transaction with Transaction Service",
                    ex
            );
        }
    }
}