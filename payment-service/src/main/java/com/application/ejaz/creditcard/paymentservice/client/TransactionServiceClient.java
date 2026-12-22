package com.application.ejaz.creditcard.paymentservice.client;

import com.application.ejaz.creditcard.paymentservice.DTO.TransactionDetailsResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class TransactionServiceClient {

    private final RestClient restClient;

    public TransactionServiceClient(
            @Value("${app.services.transaction.url}") String transactionServiceUrl
    ) {
        this.restClient = RestClient.builder()
                .baseUrl(transactionServiceUrl)
                .build();
    }

    public TransactionDetailsResponse getPendingTransaction(
            String transactionId,
            String customerJwt
    ) {

        if (transactionId == null || transactionId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction ID is required"
            );
        }

        if (customerJwt == null || customerJwt.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer JWT is required"
            );
        }

        try {
            TransactionDetailsResponse transaction = restClient.get()
                    .uri("/api/transactions/{transactionId}", transactionId)
                    .headers(headers -> headers.setBearerAuth(customerJwt))
                    .retrieve()
                    .body(TransactionDetailsResponse.class);

            if (transaction == null
                    || !transactionId.equals(transaction.id())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Invalid Transaction Service response"
                );
            }

            if (!"PURCHASE".equals(transaction.transactionType())
                    || !"PENDING".equals(transaction.status())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Transaction is not an eligible pending purchase"
                );
            }

            return transaction;

        } catch (RestClientResponseException ex) {

            int status = ex.getStatusCode().value();

            if (status == 401) {
                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Transaction authentication failed"
                );
            }

            if (status == 403) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Transaction access denied"
                );
            }

            if (status == 404) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Transaction Service request failed"
            );

        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Transaction Service unavailable",
                    ex
            );
        }
    }
}