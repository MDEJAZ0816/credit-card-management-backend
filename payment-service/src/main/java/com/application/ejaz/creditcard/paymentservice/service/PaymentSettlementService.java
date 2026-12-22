package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.DTO.ProcessingResult;
import com.application.ejaz.creditcard.paymentservice.entity.Payment;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentSettlement;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentRepository;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentSettlementRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentSettlementService {

    private final PaymentRepository paymentRepository;
    private final PaymentSettlementRepository settlementRepository;
    private final PaymentProcessingService paymentProcessingService;

    public PaymentSettlementService(
            PaymentRepository paymentRepository,
            PaymentSettlementRepository settlementRepository,
            PaymentProcessingService paymentProcessingService
    ) {
        this.paymentRepository = paymentRepository;
        this.settlementRepository = settlementRepository;
        this.paymentProcessingService = paymentProcessingService;
    }

    // Prepare settlement only. Does not capture or release credit.
    @Transactional
    public PaymentSettlement prepareSettlement(String paymentId) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));

        PaymentSettlement existing = settlementRepository
                .findByPaymentId(paymentId)
                .orElse(null);

        // Sequential retries return the existing settlement
        if (existing != null) {
            if (!existing.getTransactionId().equals(payment.getTransactionId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Settlement transaction mismatch"
                );
            }

            return existing;
        }

        if (!"PENDING".equals(payment.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending payments can be prepared for settlement"
            );
        }

        // Verify payment and matching credit reservation
        ProcessingResult result =
                paymentProcessingService.simulatePayment(paymentId);

        if (!payment.getId().equals(result.paymentId())
                || !payment.getTransactionId().equals(result.transactionId())
                || result.reservationId() == null
                || result.reservationId().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid processing result"
            );
        }

        PaymentSettlement settlement = new PaymentSettlement();

        settlement.setPaymentId(payment.getId());
        settlement.setTransactionId(payment.getTransactionId());
        settlement.setReservationId(result.reservationId());

        settlement.setStatus("PREPARED");
        settlement.setProcessingOutcome(
                result.approved() ? "SUCCESS" : "FAILED"
        );
        settlement.setProcessorReference(result.processorReference());
        settlement.setFailureReason(result.failureReason());

        return settlementRepository.saveAndFlush(settlement);
    }
}