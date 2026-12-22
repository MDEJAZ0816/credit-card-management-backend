package com.application.ejaz.creditcard.paymentservice.client;

import com.application.ejaz.creditcard.paymentservice.DTO.CreditLimitDetailsResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Component
public class CreditCaptureClient {

    private final RestClient authClient;
    private final RestClient limitClient;
    private final String paymentServiceCredential;

    public CreditCaptureClient(
            @Value("${app.services.auth.url}") String authServiceUrl,
            @Value("${app.services.limit.url}") String limitServiceUrl,
            @Value("${app.service.payment-credential}") String paymentServiceCredential
    ) {
        this.authClient = RestClient.builder()
                .baseUrl(authServiceUrl)
                .build();

        this.limitClient = RestClient.builder()
                .baseUrl(limitServiceUrl)
                .build();

        this.paymentServiceCredential = paymentServiceCredential;
    }

    // Obtain a dedicated service JWT for credit capture
    private String obtainCaptureToken() {

        try {
            Map<?, ?> response = authClient.post()
                    .uri("/internal/auth/token")
                    .header("X-Service-Credential", paymentServiceCredential)
                    .body(Map.of(
                            "serviceName", "payment-service",
                            "audience", "limit-service",
                            "permission", "LIMIT_CAPTURE"
                    ))
                    .retrieve()
                    .body(Map.class);

            if (response == null
                    || !(response.get("accessToken") instanceof String token)
                    || token.isBlank()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Auth Service returned an invalid capture token"
                );
            }

            return token;

        } catch (RestClientResponseException | ResourceAccessException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to obtain credit capture authorization",
                    ex
            );
        }
    }

    // Capture credit for a previously reserved transaction
    public CreditLimitDetailsResponse captureCredit(String transactionId) {

        if (transactionId == null || transactionId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction ID is required"
            );
        }

        String serviceToken = obtainCaptureToken();

        try {
            CreditLimitDetailsResponse response = limitClient.post()
                    .uri("/internal/limits/capture/{transactionId}", transactionId)
                    .headers(headers ->
                            headers.setBearerAuth(serviceToken)
                    )
                    .retrieve()
                    .body(CreditLimitDetailsResponse.class);

            if (response == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Limit Service returned no capture response"
                );
            }

            return response;

        } catch (RestClientResponseException ex) {

            int status = ex.getStatusCode().value();

            if (status == 401 || status == 403) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Credit capture authorization failed",
                        ex
                );
            }

            if (status == 404) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Credit reservation not found",
                        ex
                );
            }

            if (status == 409) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Credit reservation cannot be captured",
                        ex
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Credit capture failed",
                    ex
            );

        } catch (ResourceAccessException ex) {

            // The request may have reached Limit Service.
            // Do not automatically retry an uncertain capture.
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Credit capture outcome is uncertain; reconciliation required",
                    ex
            );
        }
    }
}