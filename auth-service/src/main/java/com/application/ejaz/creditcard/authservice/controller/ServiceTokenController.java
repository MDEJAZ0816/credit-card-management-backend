package com.application.ejaz.creditcard.authservice.controller;

import com.application.ejaz.creditcard.authservice.DTO.ServiceTokenRequest;
import com.application.ejaz.creditcard.authservice.security.JwtUtil;
import com.application.ejaz.creditcard.authservice.service.ServiceCredentialValidator;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/internal/auth")
public class ServiceTokenController {

    private final JwtUtil jwtUtil;
    private final ServiceCredentialValidator credentialValidator;

    public ServiceTokenController(
            JwtUtil jwtUtil,
            ServiceCredentialValidator credentialValidator
    ) {
        this.jwtUtil = jwtUtil;
        this.credentialValidator = credentialValidator;
    }

    @PostMapping("/token")
    public ResponseEntity<Map<String, Object>> generateServiceToken(
            @RequestHeader(
                    value = "X-Service-Credential",
                    required = false
            ) String credential,
            @Valid @RequestBody ServiceTokenRequest request
    ) {

        // Validate service credentials
        credentialValidator.validate(
                request.serviceName(),
                credential
        );

        // Transaction Service -> Limit Service
        boolean transactionReserveAllowed =
                "transaction-service".equals(request.serviceName())
                        && "limit-service".equals(request.audience())
                        && "LIMIT_RESERVE".equals(request.permission());

        // Payment Service -> Limit Service reservation lookup
        boolean paymentReservationReadAllowed =
                "payment-service".equals(request.serviceName())
                        && "limit-service".equals(request.audience())
                        && "LIMIT_RESERVATION_READ".equals(request.permission());

        // Payment simulation
        boolean paymentSimulationAllowed =
                "payment-service".equals(request.serviceName())
                        && "payment-service".equals(request.audience())
                        && "PAYMENT_SIMULATE".equals(request.permission());

        // Settlement preparation
        boolean paymentSettlementPrepareAllowed =
                "payment-service".equals(request.serviceName())
                        && "payment-service".equals(request.audience())
                        && "PAYMENT_SETTLEMENT_PREPARE".equals(request.permission());

        // Capture preparation
        boolean paymentCapturePrepareAllowed =
                "payment-service".equals(request.serviceName())
                        && "payment-service".equals(request.audience())
                        && "PAYMENT_CAPTURE_PREPARE".equals(request.permission());

        // Capture readiness validation
        boolean paymentCaptureReadinessAllowed =
                "payment-service".equals(request.serviceName())
                        && "payment-service".equals(request.audience())
                        && "PAYMENT_CAPTURE_READINESS".equals(request.permission());

        // NEW: Capture reconciliation
        boolean paymentCaptureReconcileAllowed =
                "payment-service".equals(request.serviceName())
                        && "payment-service".equals(request.audience())
                        && "PAYMENT_CAPTURE_RECONCILE".equals(request.permission());

        // Payment Service -> Limit Service capture/release
        boolean paymentSettlementAllowed =
                "payment-service".equals(request.serviceName())
                        && "limit-service".equals(request.audience())
                        && (
                        "LIMIT_CAPTURE".equals(request.permission())
                                || "LIMIT_RELEASE".equals(request.permission())
                );

        // Reject unauthorized service operations
        if (!transactionReserveAllowed
                && !paymentReservationReadAllowed
                && !paymentSimulationAllowed
                && !paymentSettlementPrepareAllowed
                && !paymentCapturePrepareAllowed
                && !paymentCaptureReadinessAllowed
                && !paymentCaptureReconcileAllowed
                && !paymentSettlementAllowed) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Service is not authorized for the requested operation"
            );
        }

        // Generate short-lived service JWT
        String token = jwtUtil.generateServiceToken(
                request.serviceName(),
                request.audience(),
                request.permission()
        );

        return ResponseEntity.ok(
                Map.of(
                        "accessToken", token,
                        "tokenType", "Bearer",
                        "expiresIn", 300
                )
        );
    }
}