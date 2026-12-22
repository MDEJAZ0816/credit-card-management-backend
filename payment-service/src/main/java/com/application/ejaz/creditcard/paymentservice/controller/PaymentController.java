package com.application.ejaz.creditcard.paymentservice.controller;

import com.application.ejaz.creditcard.paymentservice.DTO.PaymentRequest;
import com.application.ejaz.creditcard.paymentservice.DTO.PaymentResponse;
import com.application.ejaz.creditcard.paymentservice.service.PaymentService;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // 1. Initiate a pending payment
    @PostMapping
    public ResponseEntity<PaymentResponse> initiatePayment(
            Authentication authentication,
            @RequestHeader(
                    value = HttpHeaders.AUTHORIZATION,
                    required = false
            ) String authorization,
            @Valid @RequestBody PaymentRequest request
    ) {

        if (authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.substring(7).isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Valid Bearer token is required"
            );
        }

        String customerJwt = authorization.substring(7);

        PaymentResponse response = paymentService.initiatePayment(
                authentication.getName(),
                customerJwt,
                request.transactionId()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. Get all payments belonging to the authenticated customer
    @GetMapping
    public ResponseEntity<List<PaymentResponse>> getMyPayments(
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                paymentService.getMyPayments(authentication.getName())
        );
    }

    // 3. Get payments associated with a specific card
    @GetMapping("/cards/{cardId}")
    public ResponseEntity<List<PaymentResponse>> getPaymentsByCard(
            Authentication authentication,
            @PathVariable String cardId
    ) {

        return ResponseEntity.ok(
                paymentService.getPaymentsByCard(
                        authentication.getName(),
                        cardId
                )
        );
    }

    // 4. Get a specific payment by ID
    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentResponse> getPaymentById(
            Authentication authentication,
            @PathVariable String paymentId
    ) {

        return ResponseEntity.ok(
                paymentService.getPaymentById(
                        authentication.getName(),
                        paymentId
                )
        );
    }
}