package com.application.ejaz.creditcard.rewardsservice.service;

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
import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;

@Component
@Profile("local")
public class SyntheticSourceClient {
    private final RestClient cards;
    private final RestClient transactions;

    public SyntheticSourceClient(@Value("${app.card-service.url:http://localhost:9083}") String cardsUrl,
                                 @Value("${app.transaction-service.url:http://localhost:9084}") String transactionsUrl) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(3));
        cards = RestClient.builder().baseUrl(cardsUrl).requestFactory(factory).build();
        transactions = RestClient.builder().baseUrl(transactionsUrl).requestFactory(factory).build();
    }

    public void requireActiveCard(String cardId, String authorization) {
        CardView card = get(cards, "/api/cards/{id}", cardId, authorization, CardView.class);
        if (card == null || !cardId.equals(card.id()) || !"ACTIVE".equals(card.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Card is not active");
        }
    }

    public long pointsFor(String cardId, String transactionId, String authorization) {
        TransactionDetail detail = get(transactions, "/api/transactions/{id}", transactionId, authorization, TransactionDetail.class);
        TransactionView tx = detail == null ? null : detail.transaction();
        if (tx == null || !transactionId.equals(tx.id()) || !cardId.equals(tx.cardId())
                || !Boolean.TRUE.equals(tx.simulated()) || !"POSTED".equals(tx.status())
                || tx.postedAt() == null || !"USD".equals(tx.currency()) || tx.amount() == null
                || tx.amount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transaction is not eligible for simulated rewards");
        }
        try {
            long points = tx.amount().toBigInteger().longValueExact();
            if (points <= 0 || points > 1_000_000_000L) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Transaction is outside the simulated rewards policy");
            }
            return points;
        } catch (ArithmeticException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transaction is outside the simulated rewards policy");
        }
    }

    private <T> T get(RestClient client, String path, String id, String authorization, Class<T> type) {
        try {
            return client.get().uri(path, id).header(HttpHeaders.AUTHORIZATION, authorization).retrieve().body(type);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Source not found");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Source service unavailable");
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Source service unavailable");
        }
    }

    public record CardView(String id, String status) { }
    public record TransactionDetail(TransactionView transaction) { }
    public record TransactionView(String id, String cardId, BigDecimal amount, String currency, String status,
                                  Instant postedAt, Boolean simulated) { }
}
