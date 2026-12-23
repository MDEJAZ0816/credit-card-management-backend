package com.application.ejaz.creditcard.authservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class ServiceCredentialValidator {

    private final byte[] transactionServiceCredential;
    private final byte[] paymentServiceCredential;
    private final byte[] statementServiceCredential;

    public ServiceCredentialValidator(
            @Value("${app.service.transaction-credential}")
            String transactionCredential,

            @Value("${app.service.payment-credential}")
            String paymentCredential,

            @Value("${app.service.statement-credential}")
            String statementCredential
    ) {
        this.transactionServiceCredential =
                transactionCredential.getBytes(StandardCharsets.UTF_8);

        this.paymentServiceCredential =
                paymentCredential.getBytes(StandardCharsets.UTF_8);

        this.statementServiceCredential =
                statementCredential.getBytes(StandardCharsets.UTF_8);
    }

    public void validate(
            String serviceName,
            String providedCredential
    ) {

        if (providedCredential == null || providedCredential.isBlank()) {
            throw unauthorized();
        }

        byte[] expectedCredential;

        if ("transaction-service".equals(serviceName)) {

            expectedCredential = transactionServiceCredential;

        } else if ("payment-service".equals(serviceName)) {

            expectedCredential = paymentServiceCredential;

        } else if ("statement-service".equals(serviceName)) {

            expectedCredential = statementServiceCredential;

        } else {

            throw unauthorized();
        }

        byte[] providedBytes =
                providedCredential.getBytes(StandardCharsets.UTF_8);

        if (!MessageDigest.isEqual(
                expectedCredential,
                providedBytes
        )) {
            throw unauthorized();
        }
    }

    private ResponseStatusException unauthorized() {

        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid service credentials"
        );
    }
}