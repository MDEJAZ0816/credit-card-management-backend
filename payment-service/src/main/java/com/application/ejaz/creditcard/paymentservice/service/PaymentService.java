package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.client.TransactionServiceClient;
import com.application.ejaz.creditcard.paymentservice.DTO.PaymentResponse;
import com.application.ejaz.creditcard.paymentservice.DTO.TransactionDetailsResponse;
import com.application.ejaz.creditcard.paymentservice.entity.Payment;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentSettlement;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentRepository;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentSettlementRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final TransactionServiceClient transactionServiceClient;
    private final PaymentSettlementRepository settlementRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            TransactionServiceClient transactionServiceClient,
            PaymentSettlementRepository settlementRepository
    ) {
        this.paymentRepository = paymentRepository;
        this.transactionServiceClient = transactionServiceClient;
        this.settlementRepository = settlementRepository;
    }

    // ==========================================
    // 1. CUSTOMER: INITIATE PAYMENT
    // ==========================================

    public PaymentResponse initiatePayment(
            String customerEmail,
            String customerJwt,
            String transactionId
    ) {

        TransactionDetailsResponse transaction =
                transactionServiceClient.getPendingTransaction(
                        transactionId,
                        customerJwt
                );

        return createPendingPayment(
                transaction.id(),
                transaction.cardId(),
                customerEmail,
                transaction.amount()
        );
    }

    // ==========================================
    // 2. CREATE PENDING PAYMENT
    // ==========================================

    @Transactional
    public PaymentResponse createPendingPayment(
            String transactionId,
            String cardId,
            String customerEmail,
            BigDecimal amount
    ) {

        if (transactionId == null || transactionId.isBlank()
                || cardId == null || cardId.isBlank()
                || customerEmail == null || customerEmail.isBlank()
                || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment details"
            );
        }

        Payment existing = paymentRepository
                .findByTransactionId(transactionId)
                .orElse(null);

        if (existing != null) {

            boolean samePayment =
                    existing.getCardId().equals(cardId)
                            && existing.getCustomerEmail().equals(customerEmail)
                            && existing.getAmount().compareTo(amount) == 0;

            if (!samePayment) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Transaction already associated with different payment details"
                );
            }

            return PaymentResponse.from(existing);
        }

        Payment payment = new Payment();

        payment.setTransactionId(transactionId);
        payment.setCardId(cardId);
        payment.setCustomerEmail(customerEmail);
        payment.setAmount(amount);
        payment.setCurrency("INR");
        payment.setStatus("PENDING");
        payment.setProcessorType("SIMULATED");

        Payment saved = paymentRepository.saveAndFlush(payment);

        return PaymentResponse.from(saved);
    }

    // ==========================================
    // 3. CUSTOMER: GET ALL PAYMENTS
    // ==========================================

    @Transactional(readOnly = true)
    public List<PaymentResponse> getMyPayments(String customerEmail) {

        return paymentRepository
                .findByCustomerEmailOrderByCreatedAtDesc(customerEmail)
                .stream()
                .map(PaymentResponse::from)
                .toList();
    }

    // ==========================================
    // 4. CUSTOMER: GET PAYMENTS BY CARD
    // ==========================================

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByCard(
            String customerEmail,
            String cardId
    ) {

        return paymentRepository
                .findByCardIdAndCustomerEmailOrderByCreatedAtDesc(
                        cardId,
                        customerEmail
                )
                .stream()
                .map(PaymentResponse::from)
                .toList();
    }

    // ==========================================
    // 5. CUSTOMER: GET PAYMENT BY ID
    // ==========================================

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(
            String customerEmail,
            String paymentId
    ) {

        Payment payment = paymentRepository
                .findByIdAndCustomerEmail(paymentId, customerEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));

        return PaymentResponse.from(payment);
    }

    // ==========================================
    // 6. INTERNAL: COMPLETE CAPTURED PAYMENT
    // ==========================================

    @Transactional
    public PaymentResponse completeCapturedPayment(String paymentId) {

        // Step 1: Retrieve payment
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));

        // Step 2: Retrieve settlement
        PaymentSettlement settlement = settlementRepository
                .findByPaymentId(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment settlement not found"
                ));

        // Step 3: Validate payment and settlement relationship
        if (!payment.getId().equals(settlement.getPaymentId())
                || !payment.getTransactionId()
                .equals(settlement.getTransactionId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment and settlement relationship mismatch"
            );
        }

        // Step 4: Settlement must be CAPTURED
        if (!"CAPTURED".equals(settlement.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment cannot complete before credit capture"
            );
        }

        // Step 5: Processor must have approved
        if (!"SUCCESS".equals(settlement.getProcessingOutcome())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Settlement processing outcome is not SUCCESS"
            );
        }

        // Step 6: Idempotent completion
        if ("SUCCESS".equals(payment.getStatus())) {
            return PaymentResponse.from(payment);
        }

        // Step 7: Reject invalid payment state
        if (!"PENDING".equals(payment.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment cannot transition to SUCCESS"
            );
        }

        // Step 8: Atomic payment status update
        int updatedRows = paymentRepository.completePendingPayment(
                paymentId,
                LocalDateTime.now()
        );

        // Step 9: Handle concurrent completion
        if (updatedRows != 1) {

            Payment current = paymentRepository.findById(paymentId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Payment not found"
                    ));

            if ("SUCCESS".equals(current.getStatus())) {
                return PaymentResponse.from(current);
            }

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment status changed during completion"
            );
        }

        // Step 10: Retrieve completed payment
        Payment completedPayment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found after completion"
                ));

        return PaymentResponse.from(completedPayment);
    }
}