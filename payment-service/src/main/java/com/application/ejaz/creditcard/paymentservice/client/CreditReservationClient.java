package com.application.ejaz.creditcard.paymentservice.client;

import com.application.ejaz.creditcard.paymentservice.DTO.CreditReservationDetailsResponse;
import com.application.ejaz.creditcard.paymentservice.entity.Payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Component
public class CreditReservationClient {

    private final RestClient authClient;
    private final RestClient limitClient;
    private final String paymentServiceCredential;

    public CreditReservationClient(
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

    private String obtainServiceToken() {

        try {
            Map<?, ?> response = authClient.post()
                    .uri("/internal/auth/token")
                    .header(
                            "X-Service-Credential",
                            paymentServiceCredential
                    )
                    .body(Map.of(
                            "serviceName", "payment-service",
                            "audience", "limit-service",
                            "permission", "LIMIT_RESERVATION_READ"
                    ))
                    .retrieve()
                    .body(Map.class);

            if (response == null
                    || !(response.get("accessToken") instanceof String token)
                    || token.isBlank()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Auth Service returned an invalid service token"
                );
            }

            return token;

        } catch (RestClientResponseException | ResourceAccessException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to obtain Payment Service token",
                    ex
            );
        }
    }

    public CreditReservationDetailsResponse validateReservation(
            Payment payment
    ) {

        String serviceToken = obtainServiceToken();

        try {
            CreditReservationDetailsResponse reservation =
                    limitClient.get()
                            .uri(
                                    "/internal/limits/reservations/{transactionId}",
                                    payment.getTransactionId()
                            )
                            .headers(headers ->
                                    headers.setBearerAuth(serviceToken)
                            )
                            .retrieve()
                            .body(CreditReservationDetailsResponse.class);

            if (reservation == null
                    || !reservation.isValidForPayment(
                    payment.getTransactionId(),
                    payment.getCardId(),
                    payment.getCustomerEmail(),
                    payment.getAmount()
            )) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Payment does not match an active credit reservation"
                );
            }

            return reservation;

        } catch (RestClientResponseException ex) {

            if (ex.getStatusCode().value() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No credit reservation exists for this payment"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to validate credit reservation",
                    ex
            );

        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Limit Service is unavailable",
                    ex
            );
        }

    }
    // Retrieve reservation for settlement reconciliation.
// Does not require status RESERVED.
    public CreditReservationDetailsResponse getReservationForReconciliation(
            String transactionId
    ) {

        if (transactionId == null || transactionId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction ID is required"
            );
        }

        String serviceToken = obtainServiceToken();

        try {
            CreditReservationDetailsResponse reservation =
                    limitClient.get()
                            .uri(
                                    "/internal/limits/reservations/{transactionId}",
                                    transactionId
                            )
                            .headers(headers ->
                                    headers.setBearerAuth(serviceToken)
                            )
                            .retrieve()
                            .body(CreditReservationDetailsResponse.class);

            if (reservation == null
                    || !transactionId.equals(reservation.transactionId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Invalid reservation response"
                );
            }

            return reservation;

        } catch (RestClientResponseException ex) {

            if (ex.getStatusCode().value() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Reservation not found",
                        ex
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Reservation reconciliation lookup failed",
                    ex
            );

        } catch (ResourceAccessException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Limit Service unavailable during reconciliation",
                    ex
            );
        }
    }
}