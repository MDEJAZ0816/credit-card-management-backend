package com.application.ejaz.creditcard.rewardservice.service;

import com.application.ejaz.creditcard.rewardservice.DTO.TransactionVerificationResponse;
import com.application.ejaz.creditcard.rewardservice.client.TransactionServiceClient;
import com.application.ejaz.creditcard.rewardservice.entity.RewardAccount;
import com.application.ejaz.creditcard.rewardservice.entity.RewardRule;
import com.application.ejaz.creditcard.rewardservice.entity.RewardTransaction;
import com.application.ejaz.creditcard.rewardservice.repository.RewardAccountRepository;
import com.application.ejaz.creditcard.rewardservice.repository.RewardTransactionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class RewardEarningService {

    private static final String SOURCE_PURCHASE = "PURCHASE";
    private static final String ENTRY_EARN = "EARN";

    private final TransactionServiceClient transactionServiceClient;
    private final RewardRuleSelectionService ruleSelectionService;
    private final RewardPointsCalculator pointsCalculator;
    private final RewardAccountRepository accountRepository;
    private final RewardTransactionRepository transactionRepository;

    public RewardEarningService(
            TransactionServiceClient transactionServiceClient,
            RewardRuleSelectionService ruleSelectionService,
            RewardPointsCalculator pointsCalculator,
            RewardAccountRepository accountRepository,
            RewardTransactionRepository transactionRepository
    ) {
        this.transactionServiceClient = transactionServiceClient;
        this.ruleSelectionService = ruleSelectionService;
        this.pointsCalculator = pointsCalculator;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public RewardTransaction earnForPurchase(String transactionId) {

        if (transactionId == null || transactionId.isBlank()) {
            throw new IllegalArgumentException(
                    "Transaction ID is required"
            );
        }

        // 1. Check whether rewards were already awarded
        Optional<RewardTransaction> existingReward =
                transactionRepository
                        .findBySourceTypeAndSourceReferenceAndEntryType(
                                SOURCE_PURCHASE,
                                transactionId,
                                ENTRY_EARN
                        );

        if (existingReward.isPresent()) {
            return existingReward.get();
        }

        // 2. Verify the purchase with Transaction Service
        TransactionVerificationResponse purchase =
                transactionServiceClient.verifyTransaction(transactionId);

        if (!purchase.isEligiblePurchase()) {
            throw new IllegalStateException(
                    "Transaction is not eligible for reward earning"
            );
        }

        if (!transactionId.equals(purchase.transactionId())) {
            throw new IllegalStateException(
                    "Transaction verification returned a mismatched ID"
            );
        }

        if (purchase.createdAt() == null) {
            throw new IllegalStateException(
                    "Transaction creation timestamp is missing"
            );
        }

        // 3. Select applicable reward rule
        RewardRule rule = ruleSelectionService
                .findApplicableRule(
                        purchase.transactionType(),
                        purchase.currency(),
                        purchase.createdAt()
                )
                .orElseThrow(() -> new IllegalStateException(
                        "No applicable reward rule found"
                ));

        // 4. Calculate reward points
        long earnedPoints = pointsCalculator.calculatePoints(
                purchase.amount(),
                rule
        );

        if (earnedPoints <= 0) {
            throw new IllegalStateException(
                    "Transaction does not qualify for reward points"
            );
        }

        // 5. Ensure reward account exists
        RewardAccount account = accountRepository
                .findByCustomerEmail(purchase.customerEmail())
                .orElseGet(() -> createRewardAccount(
                        purchase.customerEmail()
                ));

        // 6. Lock account before modifying balances
        RewardAccount lockedAccount = accountRepository
                .findByCustomerEmailForUpdate(
                        purchase.customerEmail()
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Reward account not found after creation"
                ));

        if (!"ACTIVE".equals(lockedAccount.getStatus())) {
            throw new IllegalStateException(
                    "Reward account is not active"
            );
        }

        // 7. Recheck idempotency after acquiring the account lock
        Optional<RewardTransaction> duplicateReward =
                transactionRepository
                        .findBySourceTypeAndSourceReferenceAndEntryType(
                                SOURCE_PURCHASE,
                                transactionId,
                                ENTRY_EARN
                        );

        if (duplicateReward.isPresent()) {
            return duplicateReward.get();
        }

        // 8. Update reward balances safely
        try {

            lockedAccount.setTotalEarnedPoints(
                    Math.addExact(
                            lockedAccount.getTotalEarnedPoints(),
                            earnedPoints
                    )
            );

            lockedAccount.setAvailablePoints(
                    Math.addExact(
                            lockedAccount.getAvailablePoints(),
                            earnedPoints
                    )
            );

        } catch (ArithmeticException ex) {

            throw new IllegalStateException(
                    "Reward account balance overflow",
                    ex
            );
        }

        accountRepository.save(lockedAccount);

        // 9. Create auditable reward ledger entry
        RewardTransaction rewardTransaction =
                new RewardTransaction();

        rewardTransaction.setRewardAccountId(
                lockedAccount.getId()
        );

        rewardTransaction.setCustomerEmail(
                purchase.customerEmail()
        );

        rewardTransaction.setEntryType(ENTRY_EARN);
        rewardTransaction.setPoints(earnedPoints);
        rewardTransaction.setSourceType(SOURCE_PURCHASE);
        rewardTransaction.setSourceReference(transactionId);

        rewardTransaction.setDescription(
                "Reward points earned for purchase "
                        + transactionId
        );

        // 10. Configure expiry when the rule specifies it
        if (rule.getExpiryDays() != null) {

            rewardTransaction.setExpiresAt(
                    LocalDateTime.now()
                            .plusDays(rule.getExpiryDays())
            );
        }

        // 11. Save ledger entry in the same database transaction
        return transactionRepository.save(rewardTransaction);
    }

    private RewardAccount createRewardAccount(
            String customerEmail
    ) {

        RewardAccount account = new RewardAccount();

        account.setCustomerEmail(customerEmail);
        account.setStatus("ACTIVE");

        return accountRepository.saveAndFlush(account);
    }
}