package com.application.ejaz.creditcard.transactionservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class PaymentVerificationClient {

    private final RestClient authClient;
    private final RestClient paymentClient;
    private final String transactionServiceCredential;

    public PaymentVerificationClient(
            @Value("${app.services.auth.url}") String authServiceUrl,
            @Value("${app.services.payment.url}") String paymentServiceUrl,
            @Value("${app.service.transaction-credential}") String transactionServiceCredential
    ) {

        this.authClient = RestClient.builder()
                .baseUrl(authServiceUrl)
                .build();

        this.paymentClient = RestClient.builder()
                .baseUrl(paymentServiceUrl)
                .build();

        this.transactionServiceCredential = transactionServiceCredential;
    }

    // Obtain service JWT for payment verification
    private String obtainVerificationToken() {

        try {

            Map<?, ?> response = authClient.post()
                    .uri("/internal/auth/token")
                    .header(
                            "X-Service-Credential",
                            transactionServiceCredential
                    )
                    .body(Map.of(
                            "serviceName", "transaction-service",
                            "audience", "payment-service",
                            "permission", "PAYMENT_VERIFY"
                    ))
                    .retrieve()
                    .body(Map.class);

            if (response == null
                    || !(response.get("accessToken") instanceof String token)
                    || token.isBlank()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Auth Service returned an invalid verification token"
                );
            }

            return token;

        } catch (RestClientResponseException | ResourceAccessException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to obtain payment verification authorization",
                    ex
            );
        }
    }

    // Retrieve verified payment details from Payment Service
    public PaymentVerificationDetails verifyPayment(
            String transactionId
    ) {

        if (transactionId == null || transactionId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction ID is required"
            );
        }

        String serviceToken = obtainVerificationToken();

        try {

            PaymentVerificationDetails response = paymentClient.get()
                    .uri(
                            "/internal/payments/transactions/{transactionId}/verification",
                            transactionId
                    )
                    .headers(headers ->
                            headers.setBearerAuth(serviceToken)
                    )
                    .retrieve()
                    .body(PaymentVerificationDetails.class);

            if (response == null
                    || response.transactionId() == null
                    || !transactionId.equals(response.transactionId())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Invalid payment verification response"
                );
            }

            return response;

        } catch (RestClientResponseException ex) {

            if (ex.getStatusCode().value() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Payment verification record not found",
                        ex
                );
            }

            if (ex.getStatusCode().value() == 409) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Payment is not ready for transaction completion",
                        ex
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Payment verification request failed",
                    ex
            );

        } catch (ResourceAccessException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Payment Service unavailable during verification",
                    ex
            );
        }
    }

    // Typed response matching Payment Service's verification API
    public record PaymentVerificationDetails(
            String paymentId,
            String transactionId,
            String cardId,
            String customerEmail,
            BigDecimal amount,
            String currency,
            String status,
            String settlementStatus
    ) {
    }
}