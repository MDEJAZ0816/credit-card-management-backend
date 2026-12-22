package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.client.TransactionServiceClient;
import com.application.ejaz.creditcard.paymentservice.DTO.PaymentResponse;
import com.application.ejaz.creditcard.paymentservice.DTO.TransactionDetailsResponse;
import com.application.ejaz.creditcard.paymentservice.entity.Payment;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final TransactionServiceClient transactionServiceClient;

    public PaymentService(
            PaymentRepository paymentRepository,
            TransactionServiceClient transactionServiceClient
    ) {
        this.paymentRepository = paymentRepository;
        this.transactionServiceClient = transactionServiceClient;
    }

    // 1. CUSTOMER: Create pending payment using verified transaction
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

    // 2. Create pending payment record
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

    // 3. CUSTOMER: Get all owned payments
    @Transactional(readOnly = true)
    public List<PaymentResponse> getMyPayments(String customerEmail) {

        return paymentRepository
                .findByCustomerEmailOrderByCreatedAtDesc(customerEmail)
                .stream()
                .map(PaymentResponse::from)
                .toList();
    }

    // 4. CUSTOMER: Get payments for a specific card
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

    // 5. CUSTOMER: Get payment by ID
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
}