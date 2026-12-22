package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.DTO.ProcessingResult;
import com.application.ejaz.creditcard.paymentservice.client.CreditReservationClient;
import com.application.ejaz.creditcard.paymentservice.DTO.CreditReservationDetailsResponse;
import com.application.ejaz.creditcard.paymentservice.entity.Payment;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@Service
public class PaymentProcessingService {

    private final PaymentRepository paymentRepository;
    private final CreditReservationClient creditReservationClient;

    public PaymentProcessingService(
            PaymentRepository paymentRepository,
            CreditReservationClient creditReservationClient
    ) {
        this.paymentRepository = paymentRepository;
        this.creditReservationClient = creditReservationClient;
    }

    // Validate the payment and its credit reservation.
    // This does not charge a card or change financial balances.
    @Transactional(readOnly = true)
    public ProcessingResult simulatePayment(String paymentId) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));

        if (!"PENDING".equals(payment.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending payments can be processed"
            );
        }

        if (payment.getAmount() == null
                || payment.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment amount"
            );
        }

        if (!"INR".equals(payment.getCurrency())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unsupported payment currency"
            );
        }

        // Verify reservation details through Limit Service
        CreditReservationDetailsResponse reservation =
                creditReservationClient.validateReservation(payment);

        // Deterministic local simulation only
        String simulationReference = "SIM-" + payment.getId();

        return new ProcessingResult(
                payment.getId(),
                payment.getTransactionId(),
                reservation.id(),
                true,
                simulationReference,
                null
        );
    }

}