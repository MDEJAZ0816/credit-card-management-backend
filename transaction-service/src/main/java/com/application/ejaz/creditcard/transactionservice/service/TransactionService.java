package com.application.ejaz.creditcard.transactionservice.service;

import com.application.ejaz.creditcard.transactionservice.dto.TransactionRequest;
import com.application.ejaz.creditcard.transactionservice.dto.TransactionResponse;
import com.application.ejaz.creditcard.transactionservice.entity.Transaction;
import com.application.ejaz.creditcard.transactionservice.repository.TransactionRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    // 1. Create a new pending purchase transaction
    public TransactionResponse createPurchase(
            String customerEmail,
            TransactionRequest request
    ) {

        Optional<Transaction> existingTransaction =
                transactionRepository.findByCustomerEmailAndIdempotencyKey(
                        customerEmail,
                        request.idempotencyKey()
                );

        if (existingTransaction.isPresent()) {
            return validateAndReturnExisting(
                    existingTransaction.get(),
                    request
            );
        }

        try {
            return saveNewPurchase(customerEmail, request);
        } catch (DataIntegrityViolationException ex) {

            // Handle concurrent requests using the same idempotency key
            Transaction existing = transactionRepository
                    .findByCustomerEmailAndIdempotencyKey(
                            customerEmail,
                            request.idempotencyKey()
                    )
                    .orElseThrow(() -> ex);

            return validateAndReturnExisting(existing, request);
        }
    }

    @Transactional
    protected TransactionResponse saveNewPurchase(
            String customerEmail,
            TransactionRequest request
    ) {

        Transaction transaction = new Transaction();

        transaction.setCustomerEmail(customerEmail);
        transaction.setCardId(request.cardId());
        transaction.setAmount(request.amount());
        transaction.setMerchantName(request.merchantName());
        transaction.setIdempotencyKey(request.idempotencyKey());

        transaction.setCurrency("INR");
        transaction.setTransactionType("PURCHASE");
        transaction.setStatus("PENDING");

        Transaction savedTransaction =
                transactionRepository.saveAndFlush(transaction);

        return TransactionResponse.from(savedTransaction);
    }

    // 2. Get all transactions belonging to the customer
    @Transactional(readOnly = true)
    public List<TransactionResponse> getMyTransactions(
            String customerEmail
    ) {

        return transactionRepository
                .findByCustomerEmailOrderByCreatedAtDesc(customerEmail)
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    // 3. Get transactions for a specific card
    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsByCard(
            String customerEmail,
            String cardId
    ) {

        return transactionRepository
                .findByCardIdAndCustomerEmailOrderByCreatedAtDesc(
                        cardId,
                        customerEmail
                )
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    // 4. Get a transaction by ID with ownership verification
    @Transactional(readOnly = true)
    public TransactionResponse getTransactionById(
            String customerEmail,
            String transactionId
    ) {

        Transaction transaction = transactionRepository
                .findByIdAndCustomerEmail(
                        transactionId,
                        customerEmail
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"
                ));

        return TransactionResponse.from(transaction);
    }

    // Verify that an idempotency key is not reused for a different request
    private TransactionResponse validateAndReturnExisting(
            Transaction existing,
            TransactionRequest request
    ) {

        boolean sameRequest =
                existing.getCardId().equals(request.cardId())
                        && existing.getAmount().compareTo(request.amount()) == 0
                        && existing.getMerchantName().equals(request.merchantName())
                        && "PURCHASE".equals(existing.getTransactionType());

        if (!sameRequest) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Idempotency key already used for a different request"
            );
        }

        return TransactionResponse.from(existing);
    }

    // Retrieve successful purchases for Statement Service
    @Transactional(readOnly = true)
    public List<TransactionResponse> getStatementTransactions(
            String cardId,
            LocalDateTime from,
            LocalDateTime to
    ) {
        if (from == null || to == null || !from.isBefore(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid statement period"
            );
        }

        return transactionRepository
                .findByCardIdAndTransactionTypeAndStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAsc(
                        cardId,
                        "PURCHASE",
                        "SUCCESS",
                        from,
                        to
                )
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }
}