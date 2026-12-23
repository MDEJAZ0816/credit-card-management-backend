package com.application.ejaz.creditcard.statementservice.service;

import com.application.ejaz.creditcard.statementservice.DTO.CreditCardStatementResponse;
import com.application.ejaz.creditcard.statementservice.DTO.StatementDetailResponse;
import com.application.ejaz.creditcard.statementservice.entity.CreditCardStatement;
import com.application.ejaz.creditcard.statementservice.entity.StatementTransaction;
import com.application.ejaz.creditcard.statementservice.repository.CreditCardStatementRepository;
import com.application.ejaz.creditcard.statementservice.repository.StatementTransactionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class StatementQueryService {

    private final CreditCardStatementRepository statementRepository;
    private final StatementTransactionRepository transactionRepository;
    private final StatementCardOwnershipService ownershipService;

    public StatementQueryService(
            CreditCardStatementRepository statementRepository,
            StatementTransactionRepository transactionRepository,
            StatementCardOwnershipService ownershipService
    ) {
        this.statementRepository = statementRepository;
        this.transactionRepository = transactionRepository;
        this.ownershipService = ownershipService;
    }

    // 1. Retrieve all statements for the authenticated customer
    @Transactional(readOnly = true)
    public List<CreditCardStatementResponse> getMyStatements(
            String customerEmail
    ) {

        validateCustomerEmail(customerEmail);

        return statementRepository
                .findByCustomerEmailOrderByStatementDateDesc(customerEmail)
                .stream()
                .map(CreditCardStatementResponse::from)
                .toList();
    }

    // 2. Retrieve statements for a specific card
    @Transactional(readOnly = true)
    public List<CreditCardStatementResponse> getStatementsByCard(
            String customerEmail,
            String cardId
    ) {

        validateCustomerEmail(customerEmail);

        ownershipService.verifyOwnership(cardId, customerEmail);

        return statementRepository
                .findByCardIdAndCustomerEmailOrderByStatementDateDesc(
                        cardId,
                        customerEmail
                )
                .stream()
                .map(CreditCardStatementResponse::from)
                .toList();
    }

    // 3. Retrieve a statement summary by ID
    @Transactional(readOnly = true)
    public CreditCardStatementResponse getStatementById(
            String customerEmail,
            String statementId
    ) {

        CreditCardStatement statement =
                findOwnedStatement(customerEmail, statementId);

        return CreditCardStatementResponse.from(statement);
    }

    // 4. Retrieve statement with transaction details
    @Transactional(readOnly = true)
    public StatementDetailResponse getStatementDetails(
            String customerEmail,
            String statementId
    ) {

        CreditCardStatement statement =
                findOwnedStatement(customerEmail, statementId);

        List<StatementTransaction> transactions =
                transactionRepository
                        .findByStatementIdOrderByTransactionDateAsc(
                                statement.getId()
                        );

        return StatementDetailResponse.from(
                statement,
                transactions
        );
    }

    // Shared ownership-aware statement lookup
    private CreditCardStatement findOwnedStatement(
            String customerEmail,
            String statementId
    ) {

        validateCustomerEmail(customerEmail);

        if (statementId == null || statementId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Statement ID is required"
            );
        }

        return statementRepository
                .findByIdAndCustomerEmail(statementId, customerEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Statement not found"
                ));
    }

    private void validateCustomerEmail(String customerEmail) {

        if (customerEmail == null || customerEmail.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated customer identity is required"
            );
        }
    }
}