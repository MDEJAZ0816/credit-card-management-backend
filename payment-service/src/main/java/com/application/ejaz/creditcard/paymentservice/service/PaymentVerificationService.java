package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.DTO.PaymentVerificationResponse;
import com.application.ejaz.creditcard.paymentservice.entity.Payment;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentSettlement;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentRepository;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentSettlementRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentVerificationService {

    private final PaymentRepository paymentRepository;
    private final PaymentSettlementRepository settlementRepository;

    public PaymentVerificationService(
            PaymentRepository paymentRepository,
            PaymentSettlementRepository settlementRepository
    ) {
        this.paymentRepository = paymentRepository;
        this.settlementRepository = settlementRepository;
    }

    // Verify payment completion for an authorized internal service.
    // This method does not modify payment or credit balances.
    @Transactional(readOnly = true)
    public PaymentVerificationResponse verifyCompletedPayment(
            String transactionId
    ) {

        if (transactionId == null || transactionId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction ID is required"
            );
        }

        // Retrieve payment using transaction ID
        Payment payment = paymentRepository
                .findByTransactionId(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found for transaction"
                ));

        // Retrieve settlement using transaction ID
        PaymentSettlement settlement = settlementRepository
                .findByTransactionId(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Settlement not found for transaction"
                ));

        // Verify payment and settlement relationship
        if (!payment.getId().equals(settlement.getPaymentId())
                || !payment.getTransactionId()
                .equals(settlement.getTransactionId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment and settlement relationship mismatch"
            );
        }

        // Payment must be completed
        if (!"SUCCESS".equals(payment.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment has not completed successfully"
            );
        }

        // Settlement must be captured
        if (!"CAPTURED".equals(settlement.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Settlement has not been captured"
            );
        }

        // Simulated processor must have approved
        if (!"SUCCESS".equals(settlement.getProcessingOutcome())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Settlement processing outcome is not SUCCESS"
            );
        }

        return PaymentVerificationResponse.from(
                payment,
                settlement
        );
    }
}