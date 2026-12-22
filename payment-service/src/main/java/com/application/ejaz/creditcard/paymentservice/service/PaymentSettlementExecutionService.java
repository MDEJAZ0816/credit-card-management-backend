package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.client.CreditReservationClient;
import com.application.ejaz.creditcard.paymentservice.DTO.CreditReservationDetailsResponse;
import com.application.ejaz.creditcard.paymentservice.entity.Payment;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentSettlement;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentRepository;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentSettlementRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;

@Service
public class PaymentSettlementExecutionService {

    private static final Logger logger = LoggerFactory.getLogger(PaymentSettlementExecutionService.class);

    private final PaymentSettlementRepository settlementRepository;
    private final PaymentRepository paymentRepository;
    private final CreditReservationClient creditReservationClient;

    public PaymentSettlementExecutionService(
            PaymentSettlementRepository settlementRepository,
            PaymentRepository paymentRepository,
            CreditReservationClient creditReservationClient
    ) {
        this.settlementRepository = settlementRepository;
        this.paymentRepository = paymentRepository;
        this.creditReservationClient = creditReservationClient;
    }

    // Step 1: Mark settlement as CAPTURE_PENDING
    @Transactional
    public PaymentSettlement markCapturePending(String paymentId) {

        PaymentSettlement settlement = findSettlement(paymentId);
        Payment payment = findPayment(paymentId);

        validatePaymentAndSettlement(payment, settlement);

        if (!"SUCCESS".equals(settlement.getProcessingOutcome())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Settlement does not have an approved processing outcome"
            );
        }

        // Sequential idempotent retry
        if ("CAPTURE_PENDING".equals(settlement.getStatus())) {
            return settlement;
        }

        if (!"PREPARED".equals(settlement.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Settlement cannot transition to CAPTURE_PENDING"
            );
        }

        settlement.setStatus("CAPTURE_PENDING");
        settlement.setLastAttemptAt(LocalDateTime.now());

        return settlementRepository.saveAndFlush(settlement);
    }

    // Step 2: Validate capture readiness without changing balances
    @Transactional(readOnly = true)
    public PaymentSettlement validateCaptureReadiness(String paymentId) {

        PaymentSettlement settlement = findSettlement(paymentId);
        Payment payment = findPayment(paymentId);

        validatePaymentAndSettlement(payment, settlement);
        logger.info(
                "Capture readiness: paymentStatus={}, settlementStatus={}, processingOutcome={}",
                payment.getStatus(),
                settlement.getStatus(),
                settlement.getProcessingOutcome()
        );

        // Settlement must be waiting for capture
        if (!"CAPTURE_PENDING".equals(settlement.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Settlement must be CAPTURE_PENDING"
            );
        }

        // Simulated processor must have approved
        if (!"SUCCESS".equals(settlement.getProcessingOutcome())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Processing outcome must be SUCCESS"
            );
        }

        // Verify reservation using Limit Service
        CreditReservationDetailsResponse reservation =
                creditReservationClient.validateReservation(payment);
        logger.info(
                "Reservation validation: expectedReservationId={}, actualReservationId={}, reservationStatus={}",
                settlement.getReservationId(),
                reservation.id(),
                reservation.status()
        );

        // Reservation must match the settlement
        if (!settlement.getReservationId().equals(reservation.id())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Settlement reservation ID does not match"
            );
        }

        return settlement;
    }

    // Validate payment and settlement relationship
    private void validatePaymentAndSettlement(
            Payment payment,
            PaymentSettlement settlement
    ) {

        if (!"PENDING".equals(payment.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment must be PENDING"
            );
        }

        if (!payment.getTransactionId()
                .equals(settlement.getTransactionId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment and settlement transaction mismatch"
            );
        }
    }

    // Retrieve payment
    private Payment findPayment(String paymentId) {

        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));
    }

    // Retrieve settlement
    private PaymentSettlement findSettlement(String paymentId) {

        return settlementRepository.findByPaymentId(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Settlement not found"
                ));
    }
}