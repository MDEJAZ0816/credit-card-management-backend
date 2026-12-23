package com.application.ejaz.creditcard.transactionservice.service;

import com.application.ejaz.creditcard.transactionservice.client.PaymentVerificationClient;
import com.application.ejaz.creditcard.transactionservice.client.PaymentVerificationClient.PaymentVerificationDetails;
import com.application.ejaz.creditcard.transactionservice.dto.TransactionResponse;
import com.application.ejaz.creditcard.transactionservice.entity.Transaction;
import com.application.ejaz.creditcard.transactionservice.repository.TransactionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class TransactionCompletionService {

    private final TransactionRepository transactionRepository;
    private final PaymentVerificationClient paymentVerificationClient;
    private final TransactionTemplate transactionTemplate;

    public TransactionCompletionService(
            TransactionRepository transactionRepository,
            PaymentVerificationClient paymentVerificationClient,
            TransactionTemplate transactionTemplate
    ) {
        this.transactionRepository = transactionRepository;
        this.paymentVerificationClient = paymentVerificationClient;
        this.transactionTemplate = transactionTemplate;
    }

    // Complete a purchase only after verified payment success.
    public TransactionResponse completePurchase(String transactionId) {

        if (transactionId == null || transactionId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction ID is required"
            );
        }

        // Step 1: Retrieve the existing transaction
        Transaction transaction = findTransaction(transactionId);

        if (!"PURCHASE".equals(transaction.getTransactionType())) {
            throw conflict("Only PURCHASE transactions can be completed");
        }

        // Step 2: Verify payment through authenticated service call
        PaymentVerificationDetails payment =
                paymentVerificationClient.verifyPayment(transactionId);

        // Step 3: Validate payment and settlement states
        if (!"SUCCESS".equals(payment.status())) {
            throw conflict("Payment must be SUCCESS");
        }

        if (!"CAPTURED".equals(payment.settlementStatus())) {
            throw conflict("Settlement must be CAPTURED");
        }

        // Step 4: Validate transaction and payment details
        validatePaymentMatchesTransaction(transaction, payment);

        // Step 5: Atomically update transaction in local DB
        return transactionTemplate.execute(status -> {

            Transaction current = findTransaction(transactionId);

            if (!"PURCHASE".equals(current.getTransactionType())) {
                throw conflict("Transaction is not a PURCHASE");
            }

            // Idempotent completion
            if ("SUCCESS".equals(current.getStatus())) {
                return TransactionResponse.from(current);
            }

            if (!"PENDING".equals(current.getStatus())) {
                throw conflict(
                        "Transaction cannot transition to SUCCESS"
                );
            }

            int updatedRows = transactionRepository.completePendingPurchase(
                    transactionId,
                    LocalDateTime.now()
            );

            if (updatedRows != 1) {

                Transaction latest = findTransaction(transactionId);

                if ("SUCCESS".equals(latest.getStatus())) {
                    return TransactionResponse.from(latest);
                }

                throw conflict(
                        "Transaction status changed during completion"
                );
            }

            Transaction completed = findTransaction(transactionId);

            return TransactionResponse.from(completed);
        });
    }

    // Validate payment matches the original transaction
    private void validatePaymentMatchesTransaction(
            Transaction transaction,
            PaymentVerificationDetails payment
    ) {

        if (payment.paymentId() == null
                || payment.transactionId() == null
                || payment.cardId() == null
                || payment.customerEmail() == null
                || payment.amount() == null
                || payment.currency() == null) {

            throw conflict("Payment verification response is incomplete");
        }

        boolean matches =
                transaction.getId().equals(payment.transactionId())
                        && transaction.getCardId().equals(payment.cardId())
                        && transaction.getCustomerEmail()
                        .equals(payment.customerEmail())
                        && transaction.getAmount()
                        .compareTo(payment.amount()) == 0
                        && transaction.getCurrency()
                        .equals(payment.currency());

        if (!matches) {
            throw conflict(
                    "Payment details do not match the transaction"
            );
        }
    }

    private Transaction findTransaction(String transactionId) {

        return transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"
                ));
    }

    private ResponseStatusException conflict(String message) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }
}