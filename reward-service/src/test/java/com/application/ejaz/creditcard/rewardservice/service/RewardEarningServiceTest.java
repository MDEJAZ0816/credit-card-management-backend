package com.application.ejaz.creditcard.rewardservice.service;

import com.application.ejaz.creditcard.rewardservice.DTO.TransactionVerificationResponse;
import com.application.ejaz.creditcard.rewardservice.client.TransactionServiceClient;
import com.application.ejaz.creditcard.rewardservice.entity.RewardAccount;
import com.application.ejaz.creditcard.rewardservice.entity.RewardRule;
import com.application.ejaz.creditcard.rewardservice.entity.RewardTransaction;
import com.application.ejaz.creditcard.rewardservice.repository.RewardAccountRepository;
import com.application.ejaz.creditcard.rewardservice.repository.RewardTransactionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RewardEarningServiceTest {

    private TransactionServiceClient transactionServiceClient;
    private RewardRuleSelectionService ruleSelectionService;
    private RewardPointsCalculator pointsCalculator;
    private RewardAccountRepository accountRepository;
    private RewardTransactionRepository transactionRepository;

    private RewardEarningService earningService;

    @BeforeEach
    void setUp() {

        transactionServiceClient = mock(TransactionServiceClient.class);
        ruleSelectionService = mock(RewardRuleSelectionService.class);
        pointsCalculator = mock(RewardPointsCalculator.class);
        accountRepository = mock(RewardAccountRepository.class);
        transactionRepository = mock(RewardTransactionRepository.class);

        earningService = new RewardEarningService(
                transactionServiceClient,
                ruleSelectionService,
                pointsCalculator,
                accountRepository,
                transactionRepository
        );
    }

    @Test
    void shouldReturnExistingRewardWithoutProcessingAgain() {

        String transactionId =
                "6ff4b18e-7462-4baf-a81c-ac6747a8c8fa";

        RewardTransaction existingReward = new RewardTransaction();

        existingReward.setId("existing-reward-id");
        existingReward.setSourceType("PURCHASE");
        existingReward.setSourceReference(transactionId);
        existingReward.setEntryType("EARN");
        existingReward.setPoints(20L);

        when(transactionRepository
                .findBySourceTypeAndSourceReferenceAndEntryType(
                        "PURCHASE",
                        transactionId,
                        "EARN"
                ))
                .thenReturn(Optional.of(existingReward));

        RewardTransaction result =
                earningService.earnForPurchase(transactionId);

        assertNotNull(result);
        assertEquals("existing-reward-id", result.getId());
        assertEquals(20L, result.getPoints());

        verifyNoInteractions(transactionServiceClient);
        verifyNoInteractions(accountRepository);

        verify(transactionRepository, never())
                .save(any(RewardTransaction.class));
    }

    @Test
    void shouldRejectMissingTransactionId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> earningService.earnForPurchase(null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> earningService.earnForPurchase(" ")
        );

        verifyNoInteractions(transactionServiceClient);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldAwardPointsForSuccessfulPurchase() {

        String transactionId =
                "6ff4b18e-7462-4baf-a81c-ac6747a8c8fa";

        String customerEmail =
                "ejaz.creditcard.test@example.com";

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 12, 23, 1, 47, 36);

        // No previous reward
        when(transactionRepository
                .findBySourceTypeAndSourceReferenceAndEntryType(
                        "PURCHASE",
                        transactionId,
                        "EARN"
                ))
                .thenReturn(Optional.empty());

        // Verified purchase
        TransactionVerificationResponse purchase =
                new TransactionVerificationResponse(
                        transactionId,
                        "01b65927-a09b-4a2d-8d71-84ad1be74e38",
                        customerEmail,
                        new BigDecimal("2000.00"),
                        "INR",
                        "PURCHASE",
                        "SUCCESS",
                        "Amazon",
                        null,
                        createdAt,
                        createdAt.plusMinutes(5)
                );

        when(transactionServiceClient.verifyTransaction(transactionId))
                .thenReturn(purchase);

        // Reward rule
        RewardRule rule = new RewardRule();

        rule.setRuleCode("STANDARD_PURCHASE");
        rule.setPointsPerUnit(1);
        rule.setAmountPerUnit(new BigDecimal("100.00"));
        rule.setMinimumTransactionAmount(new BigDecimal("500.00"));

        when(ruleSelectionService.findApplicableRule(
                "PURCHASE",
                "INR",
                createdAt
        )).thenReturn(Optional.of(rule));

        // Calculated points
        when(pointsCalculator.calculatePoints(
                new BigDecimal("2000.00"),
                rule
        )).thenReturn(20L);

        // Existing reward account
        RewardAccount account = new RewardAccount();

        account.setId("reward-account-001");
        account.setCustomerEmail(customerEmail);
        account.setStatus("ACTIVE");
        account.setTotalEarnedPoints(0L);
        account.setAvailablePoints(0L);

        when(accountRepository.findByCustomerEmail(customerEmail))
                .thenReturn(Optional.of(account));

        when(accountRepository.findByCustomerEmailForUpdate(customerEmail))
                .thenReturn(Optional.of(account));

        when(accountRepository.save(any(RewardAccount.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Saved ledger
        when(transactionRepository.save(any(RewardTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Execute earning
        RewardTransaction result =
                earningService.earnForPurchase(transactionId);

        // Verify ledger
        assertNotNull(result);
        assertEquals(20L, result.getPoints());
        assertEquals("EARN", result.getEntryType());
        assertEquals("PURCHASE", result.getSourceType());
        assertEquals(transactionId, result.getSourceReference());
        assertEquals(customerEmail, result.getCustomerEmail());
        assertEquals("reward-account-001", result.getRewardAccountId());

        // Verify balances
        assertEquals(20L, account.getTotalEarnedPoints());
        assertEquals(20L, account.getAvailablePoints());

        // Verify one ledger entry
        ArgumentCaptor<RewardTransaction> captor =
                ArgumentCaptor.forClass(RewardTransaction.class);

        verify(transactionRepository, times(1))
                .save(captor.capture());

        assertEquals(20L, captor.getValue().getPoints());

        // Verify account update
        verify(accountRepository, times(1))
                .save(account);

        // Verify account lock
        verify(accountRepository, times(1))
                .findByCustomerEmailForUpdate(customerEmail);
    }
}