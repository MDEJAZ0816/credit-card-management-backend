package com.application.ejaz.creditcard.paymentservice.service;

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

@Component
@Profile("local")
public class CardOwnershipClient {
    private final RestClient client;

    public CardOwnershipClient(@Value("${app.card-service.url:http://localhost:9083}") String baseUrl) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(3));
        client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    public void requirePayableCard(String cardId, String authorization) {
        try {
            CardView card = client.get().uri("/api/cards/{id}", cardId)
                    .header(HttpHeaders.AUTHORIZATION, authorization).retrieve().body(CardView.class);
            if (card == null || !("ACTIVE".equals(card.status()) || "BLOCKED".equals(card.status()))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Card cannot receive a simulated payment");
            }
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found");
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Card service unavailable");
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Card service unavailable");
        }
    }

    public record CardView(String status) { }
}
