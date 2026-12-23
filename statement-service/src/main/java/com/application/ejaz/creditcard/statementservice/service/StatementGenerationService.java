package com.application.ejaz.creditcard.statementservice.service;

import com.application.ejaz.creditcard.statementservice.DTO.CardStatementVerificationResponse;
import com.application.ejaz.creditcard.statementservice.DTO.CreditCardStatementResponse;
import com.application.ejaz.creditcard.statementservice.DTO.StatementGenerationRequest;
import com.application.ejaz.creditcard.statementservice.DTO.TransactionStatementResponse;
import com.application.ejaz.creditcard.statementservice.client.StatementTransactionClient;
import com.application.ejaz.creditcard.statementservice.entity.CreditCardStatement;
import com.application.ejaz.creditcard.statementservice.entity.StatementTransaction;
import com.application.ejaz.creditcard.statementservice.repository.CreditCardStatementRepository;
import com.application.ejaz.creditcard.statementservice.repository.StatementTransactionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class StatementGenerationService {

    private final StatementBillingCycleService billingCycleService;
    private final StatementCardOwnershipService ownershipService;
    private final StatementTransactionClient transactionClient;
    private final CreditCardStatementRepository statementRepository;
    private final StatementTransactionRepository transactionRepository;

    public StatementGenerationService(
            StatementBillingCycleService billingCycleService,
            StatementCardOwnershipService ownershipService,
            StatementTransactionClient transactionClient,
            CreditCardStatementRepository statementRepository,
            StatementTransactionRepository transactionRepository
    ) {
        this.billingCycleService = billingCycleService;
        this.ownershipService = ownershipService;
        this.transactionClient = transactionClient;
        this.statementRepository = statementRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public CreditCardStatementResponse generateStatement(
            String customerEmail,
            StatementGenerationRequest request
    ) {

        // 1. Validate billing cycle
        billingCycleService.validateBillingCycle(request);

        // 2. Verify card ownership
        CardStatementVerificationResponse card =
                ownershipService.verifyOwnership(
                        request.cardId(),
                        customerEmail
                );

        // 3. Prevent duplicate statements
        boolean exists =
                statementRepository
                        .existsByCardIdAndCycleStartDateAndCycleEndDate(
                                request.cardId(),
                                request.cycleStartDate(),
                                request.cycleEndDate()
                        );

        if (exists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Statement already exists for this billing cycle"
            );
        }

        // 4. Convert billing dates to transaction timestamps
        LocalDateTime from =
                request.cycleStartDate().atStartOfDay();

        LocalDateTime to =
                request.cycleEndDate()
                        .plusDays(1)
                        .atStartOfDay();

        // 5. Retrieve successful purchases
        List<TransactionStatementResponse> transactions =
                transactionClient.getStatementTransactions(
                        request.cardId(),
                        from,
                        to
                );

        // 6. Validate returned transactions and calculate purchases
        BigDecimal totalPurchases = BigDecimal.ZERO;

        for (TransactionStatementResponse transaction : transactions) {

            if (transaction.id() == null
                    || transaction.id().isBlank()
                    || !request.cardId().equals(transaction.cardId())
                    || !"PURCHASE".equals(transaction.transactionType())
                    || !"SUCCESS".equals(transaction.status())
                    || transaction.amount() == null
                    || transaction.amount().compareTo(BigDecimal.ZERO) <= 0
                    || !"INR".equals(transaction.currency())
                    || transaction.createdAt() == null
                    || transaction.createdAt().isBefore(from)
                    || !transaction.createdAt().isBefore(to)) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Transaction Service returned invalid statement data"
                );
            }

            totalPurchases = totalPurchases.add(transaction.amount());
        }

        // 7. Create purchase-only statement
        CreditCardStatement statement = new CreditCardStatement();

        statement.setCardId(request.cardId());
        statement.setCustomerEmail(card.customerEmail());

        statement.setCycleStartDate(request.cycleStartDate());
        statement.setCycleEndDate(request.cycleEndDate());

        statement.setStatementDate(
                billingCycleService.calculateStatementDate(
                        request.cycleEndDate()
                )
        );

        statement.setPaymentDueDate(
                billingCycleService.calculatePaymentDueDate(
                        statement.getStatementDate()
                )
        );

        statement.setOpeningBalance(BigDecimal.ZERO);
        statement.setTotalPurchases(totalPurchases);
        statement.setTotalPayments(BigDecimal.ZERO);
        statement.setTotalCredits(BigDecimal.ZERO);

        // Financial balance is not finalized in Stage 1.
        statement.setClosingBalance(BigDecimal.ZERO);
        statement.setAmountDue(BigDecimal.ZERO);

        // Keep statement in DRAFT until full billing is implemented.
        statement.setStatus("DRAFT");

        CreditCardStatement savedStatement =
                statementRepository.saveAndFlush(statement);

        // 8. Save individual purchase transactions
        for (TransactionStatementResponse transaction : transactions) {

            StatementTransaction lineItem = new StatementTransaction();

            lineItem.setStatementId(savedStatement.getId());
            lineItem.setTransactionId(transaction.id());
            lineItem.setCardId(transaction.cardId());

            lineItem.setTransactionType(transaction.transactionType());
            lineItem.setDescription(transaction.merchantName());

            lineItem.setTransactionDate(transaction.createdAt());
            lineItem.setAmount(transaction.amount());
            lineItem.setCurrency(transaction.currency());

            lineItem.setEntryType("DEBIT");
            lineItem.setSourceStatus(transaction.status());

            transactionRepository.save(lineItem);
        }

        transactionRepository.flush();

        // 9. Return statement summary
        return CreditCardStatementResponse.from(savedStatement);
    }
}