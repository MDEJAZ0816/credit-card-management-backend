package com.application.ejaz.creditcard.fraudservice.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;

@Component
@Profile("local")
public class SyntheticTransactionClient {
    private final RestClient client;

    public SyntheticTransactionClient(@Value("${app.transaction-service.url:http://localhost:9084}") String baseUrl) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(3));
        client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    public UUID requireEligibleTransaction(UUID id, String authorization) {
        TransactionDetail detail;
        try {
            detail = client.get().uri("/api/transactions/{id}", id)
                    .header(HttpHeaders.AUTHORIZATION, authorization).retrieve().body(TransactionDetail.class);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Transaction service unavailable");
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Transaction service unavailable");
        }
        TransactionView transaction = detail == null ? null : detail.transaction();
        if (transaction == null || !id.toString().equals(transaction.id()) || !Boolean.TRUE.equals(transaction.simulated())
                || !("AUTHORIZED_PENDING".equals(transaction.status()) || "POSTED".equals(transaction.status()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transaction is not eligible for a simulated alert");
        }
        try {
            return UUID.fromString(transaction.cardId());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Invalid transaction service response");
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TransactionDetail(TransactionView transaction) { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TransactionView(String id, String cardId, String status, Boolean simulated) { }
}
