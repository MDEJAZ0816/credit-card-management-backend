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

        // Payment Service: Recover verified local capture failure
        boolean paymentCaptureRecoverAllowed =
                "payment-service".equals(request.serviceName())
                        && "payment-service".equals(request.audience())
                        && "PAYMENT_CAPTURE_RECOVER".equals(request.permission());

        // Capture reconciliation
        boolean paymentCaptureReconcileAllowed =
                "payment-service".equals(request.serviceName())
                        && "payment-service".equals(request.audience())
                        && "PAYMENT_CAPTURE_RECONCILE".equals(request.permission());

        // Execute credit capture
        boolean paymentCaptureExecuteAllowed =
                "payment-service".equals(request.serviceName())
                        && "payment-service".equals(request.audience())
                        && "PAYMENT_CAPTURE_EXECUTE".equals(request.permission());

        // Complete payment after confirmed capture
        boolean paymentCompleteAllowed =
                "payment-service".equals(request.serviceName())
                        && "payment-service".equals(request.audience())
                        && "PAYMENT_COMPLETE".equals(request.permission());

        // Transaction Service verifies completed payment
        boolean transactionPaymentVerifyAllowed =
                "transaction-service".equals(request.serviceName())
                        && "payment-service".equals(request.audience())
                        && "PAYMENT_VERIFY".equals(request.permission());

        // Payment Service completes verified transaction
        boolean paymentTransactionCompleteAllowed =
                "payment-service".equals(request.serviceName())
                        && "transaction-service".equals(request.audience())
                        && "TRANSACTION_COMPLETE".equals(request.permission());

        // Recover failed transaction synchronizations
        boolean paymentSyncRecoverAllowed =
                "payment-service".equals(request.serviceName())
                        && "payment-service".equals(request.audience())
                        && "PAYMENT_SYNC_RECOVER".equals(request.permission());

        // Statement Service: Read card details for statement generation
        // Statement Service: Read card details for statement generation
        boolean statementCardReadAllowed =
                "statement-service".equals(request.serviceName())
                        && "card-service".equals(request.audience())
                        && "CARD_STATEMENT_READ".equals(request.permission());

        // Statement Service -> Transaction Service
        boolean statementTransactionReadAllowed =
                "statement-service".equals(request.serviceName())
                        && "transaction-service".equals(request.audience())
                        && "TRANSACTION_STATEMENT_READ".equals(request.permission());

        // Reward Service -> Transaction Service
        boolean rewardTransactionReadAllowed =
                "reward-service".equals(request.serviceName())
                        && "transaction-service".equals(request.audience())
                        && "TRANSACTION_REWARD_READ".equals(request.permission());

        // Transaction Service -> Reward Service
        boolean transactionRewardEarnAllowed =
                "transaction-service".equals(request.serviceName())
                        && "reward-service".equals(request.audience())
                        && "REWARD_EARN".equals(request.permission());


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
                && !paymentCaptureExecuteAllowed
                && !paymentCompleteAllowed
                && !transactionPaymentVerifyAllowed
                && !paymentTransactionCompleteAllowed
                && !paymentSyncRecoverAllowed
                && !paymentCaptureRecoverAllowed
                && !statementCardReadAllowed
                && !statementTransactionReadAllowed
                && !rewardTransactionReadAllowed
                && !transactionRewardEarnAllowed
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