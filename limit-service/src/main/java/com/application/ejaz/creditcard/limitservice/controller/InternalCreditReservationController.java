package com.application.ejaz.creditcard.limitservice.controller;

import com.application.ejaz.creditcard.limitservice.DTO.CreditLimitResponse;
import com.application.ejaz.creditcard.limitservice.DTO.CreditReservationRequest;
import com.application.ejaz.creditcard.limitservice.DTO.CreditReservationResponse;
import com.application.ejaz.creditcard.limitservice.service.CreditLimitService;
import com.application.ejaz.creditcard.limitservice.service.CreditReservationQueryService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/limits")
public class InternalCreditReservationController {

    private final CreditLimitService creditLimitService;
    private final CreditReservationQueryService reservationQueryService;

    public InternalCreditReservationController(
            CreditLimitService creditLimitService,
            CreditReservationQueryService reservationQueryService
    ) {
        this.creditLimitService = creditLimitService;
        this.reservationQueryService = reservationQueryService;
    }

    // 1. Reserve credit for a pending transaction
    @PostMapping("/reserve")
    public ResponseEntity<CreditLimitResponse> reserveCredit(
            @Valid @RequestBody CreditReservationRequest request
    ) {

        CreditLimitResponse response = creditLimitService.reserveCredit(
                request.transactionId(),
                request.cardId(),
                request.customerEmail(),
                request.amount()
        );

        return ResponseEntity.ok(response);
    }

    // 2. Release reserved credit after an authorized failure or cancellation
    @PostMapping("/release/{transactionId}")
    public ResponseEntity<CreditLimitResponse> releaseCredit(
            @PathVariable String transactionId
    ) {

        return ResponseEntity.ok(
                creditLimitService.releaseCredit(transactionId)
        );
    }

    // 3. Capture reserved credit after authorized processing success
    @PostMapping("/capture/{transactionId}")
    public ResponseEntity<CreditLimitResponse> captureCredit(
            @PathVariable String transactionId
    ) {

        return ResponseEntity.ok(
                creditLimitService.captureCredit(transactionId)
        );
    }

    // 4. Retrieve reservation details for authorized internal services
    @GetMapping("/reservations/{transactionId}")
    public ResponseEntity<CreditReservationResponse> getReservation(
            @PathVariable String transactionId
    ) {

        return ResponseEntity.ok(
                CreditReservationResponse.from(
                        reservationQueryService.getReservationByTransactionId(
                                transactionId
                        )
                )
        );
    }
}