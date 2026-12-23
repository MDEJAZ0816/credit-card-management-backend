package com.application.ejaz.creditcard.statementservice.client;

import com.application.ejaz.creditcard.statementservice.DTO.TransactionStatementResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class StatementTransactionClient {

    private final RestClient restClient;
    private final StatementServiceTokenClient tokenClient;

    public StatementTransactionClient(
            @Value("${app.services.transaction.url}") String transactionServiceUrl,
            StatementServiceTokenClient tokenClient
    ) {
        this.restClient = RestClient.builder()
                .baseUrl(transactionServiceUrl)
                .build();

        this.tokenClient = tokenClient;
    }

    public List<TransactionStatementResponse> getStatementTransactions(
            String cardId,
            LocalDateTime from,
            LocalDateTime to
    ) {

        if (cardId == null || cardId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Card ID is required"
            );
        }

        if (from == null || to == null || !from.isBefore(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid statement period"
            );
        }

        String serviceToken =
                tokenClient.getTransactionStatementReadToken();

        try {

            List<TransactionStatementResponse> transactions =
                    restClient.get()
                            .uri(uriBuilder -> uriBuilder
                                    .path(
                                            "/internal/transactions/cards/{cardId}/statement"
                                    )
                                    .queryParam("from", from.toString())
                                    .queryParam("to", to.toString())
                                    .build(cardId)
                            )
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    "Bearer " + serviceToken
                            )
                            .retrieve()
                            .body(
                                    new ParameterizedTypeReference<
                                            List<TransactionStatementResponse>
                                            >() {}
                            );

            if (transactions == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Transaction Service returned an invalid response"
                );
            }

            return transactions;

        } catch (HttpClientErrorException.Unauthorized ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Transaction Service rejected internal authentication",
                    ex
            );

        } catch (HttpClientErrorException.Forbidden ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Transaction Service rejected internal authorization",
                    ex
            );

        } catch (RestClientException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to retrieve statement transactions",
                    ex
            );
        }
    }
}