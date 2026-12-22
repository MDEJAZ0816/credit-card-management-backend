package com.application.ejaz.creditcard.transactionservice.service;

import com.application.ejaz.creditcard.transactionservice.client.CardServiceClient;
import com.application.ejaz.creditcard.transactionservice.client.LimitServiceClient;
import com.application.ejaz.creditcard.transactionservice.DTO.CardValidationResponse;
import com.application.ejaz.creditcard.transactionservice.entity.Transaction;
import com.application.ejaz.creditcard.transactionservice.repository.TransactionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TransactionProcessingService {

    private final TransactionRepository transactionRepository;
    private final CardServiceClient cardServiceClient;
    private final LimitServiceClient limitServiceClient;

    public TransactionProcessingService(
            TransactionRepository transactionRepository,
            CardServiceClient cardServiceClient,
            LimitServiceClient limitServiceClient
    ) {
        this.transactionRepository = transactionRepository;
        this.cardServiceClient = cardServiceClient;
        this.limitServiceClient = limitServiceClient;
    }

    // 1. Retrieve an existing pending purchase
    @Transactional(readOnly = true)
    public Transaction getPendingTransaction(String transactionId) {

        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"
                ));

        if (!"PURCHASE".equals(transaction.getTransactionType())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only purchase transactions can be processed"
            );
        }

        if (!"PENDING".equals(transaction.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transaction is not pending"
            );
        }

        return transaction;
    }

    // 2. Verify transaction ownership and card reference
    @Transactional(readOnly = true)
    public Transaction validatePendingPurchase(
            String transactionId,
            String cardId,
            String customerEmail
    ) {

        Transaction transaction = getPendingTransaction(transactionId);

        if (!transaction.getCardId().equals(cardId)
                || !transaction.getCustomerEmail().equals(customerEmail)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transaction details do not match"
            );
        }

        return transaction;
    }

    // 3. Validate card ownership and active status
    @Transactional(readOnly = true)
    public Transaction validatePurchaseCard(
            String transactionId,
            String cardId,
            String customerEmail,
            String customerJwt
    ) {

        Transaction transaction = validatePendingPurchase(
                transactionId,
                cardId,
                customerEmail
        );

        CardValidationResponse card =
                cardServiceClient.validateCard(
                        transaction.getCardId(),
                        customerJwt
                );

        if (!transaction.getCardId().equals(card.id())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transaction card does not match validated card"
            );
        }

        if (!card.isEligibleForTransaction()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Card is not eligible for transactions"
            );
        }

        return transaction;
    }

    // 4. Validate and reserve credit for a pending purchase
    public void validateAndReservePurchase(
            String transactionId,
            String cardId,
            String customerEmail,
            String customerJwt
    ) {

        // Validate transaction and card
        Transaction transaction = validatePurchaseCard(
                transactionId,
                cardId,
                customerEmail,
                customerJwt
        );

        // Reserve the exact transaction amount
        limitServiceClient.reserveCredit(
                transaction.getId(),
                transaction.getCardId(),
                transaction.getCustomerEmail(),
                transaction.getAmount()
        );

        // Transaction remains PENDING.
        // No payment has been approved or settled yet.
    }
}