package com.application.ejaz.creditcard.rewardservice.service;

import com.application.ejaz.creditcard.rewardservice.DTO.RewardRedemptionRequest;
import com.application.ejaz.creditcard.rewardservice.DTO.RewardRedemptionResponse;
import com.application.ejaz.creditcard.rewardservice.entity.RewardAccount;
import com.application.ejaz.creditcard.rewardservice.entity.RewardRedemption;
import com.application.ejaz.creditcard.rewardservice.repository.RewardAccountRepository;
import com.application.ejaz.creditcard.rewardservice.repository.RewardRedemptionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class RewardRedemptionService {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_PENDING = "PENDING";

    private final RewardAccountRepository accountRepository;
    private final RewardRedemptionRepository redemptionRepository;

    public RewardRedemptionService(
            RewardAccountRepository accountRepository,
            RewardRedemptionRepository redemptionRepository
    ) {
        this.accountRepository = accountRepository;
        this.redemptionRepository = redemptionRepository;
    }

    // ==========================================
    // 1. CREATE PENDING REDEMPTION
    // ==========================================

    @Transactional
    public RewardRedemptionResponse requestRedemption(
            String customerEmail,
            RewardRedemptionRequest request
    ) {

        validateCustomer(customerEmail);
        validateRequest(request);

        // 1. Check idempotency before acquiring the lock
        RewardRedemption existing = redemptionRepository
                .findByCustomerEmailAndIdempotencyKey(
                        customerEmail,
                        request.idempotencyKey()
                )
                .orElse(null);

        if (existing != null) {
            return validateExisting(existing, request);
        }

        // 2. Lock customer reward account
        RewardAccount account = accountRepository
                .findByCustomerEmailForUpdate(customerEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reward account not found"
                ));

        // 3. Validate account status
        if (!STATUS_ACTIVE.equals(account.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Reward account is not active"
            );
        }

        // 4. Recheck idempotency after locking
        existing = redemptionRepository
                .findByCustomerEmailAndIdempotencyKey(
                        customerEmail,
                        request.idempotencyKey()
                )
                .orElse(null);

        if (existing != null) {
            return validateExisting(existing, request);
        }

        // 5. Calculate points already reserved
        List<RewardRedemption> pendingRedemptions =
                redemptionRepository
                        .findByCustomerEmailAndStatusOrderByCreatedAtDesc(
                                customerEmail,
                                STATUS_PENDING
                        );

        long reservedPoints = 0;

        try {
            for (RewardRedemption redemption : pendingRedemptions) {
                reservedPoints = Math.addExact(
                        reservedPoints,
                        redemption.getPoints()
                );
            }
        } catch (ArithmeticException ex) {
            throw new IllegalStateException(
                    "Pending redemption points exceed supported range",
                    ex
            );
        }

        // 6. Calculate spendable points
        long spendablePoints;

        try {
            spendablePoints = Math.subtractExact(
                    account.getAvailablePoints(),
                    reservedPoints
            );
        } catch (ArithmeticException ex) {
            throw new IllegalStateException(
                    "Reward balance calculation overflow",
                    ex
            );
        }

        // 7. Validate sufficient points
        if (spendablePoints < request.points()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient available reward points"
            );
        }

        // 8. Create pending redemption
        RewardRedemption redemption = new RewardRedemption();

        redemption.setRewardAccountId(account.getId());
        redemption.setCustomerEmail(customerEmail);
        redemption.setPoints(request.points());
        redemption.setRedemptionType(request.redemptionType());
        redemption.setIdempotencyKey(request.idempotencyKey());

        redemption.setStatus(STATUS_PENDING);

        // Fulfillment has not occurred
        redemption.setFulfillmentReference(null);
        redemption.setFailureReason(null);

        // 9. Persist redemption
        RewardRedemption saved =
                redemptionRepository.saveAndFlush(redemption);

        // Do not deduct points or create a REDEEM ledger entry yet.
        // Pending reservations are calculated from redemption records.

        return RewardRedemptionResponse.from(saved);
    }

    // ==========================================
    // 2. RETRIEVE CUSTOMER REDEMPTIONS
    // ==========================================

    @Transactional(readOnly = true)
    public List<RewardRedemptionResponse> getMyRedemptions(
            String customerEmail
    ) {

        validateCustomer(customerEmail);

        return redemptionRepository
                .findByCustomerEmailOrderByCreatedAtDesc(customerEmail)
                .stream()
                .map(RewardRedemptionResponse::from)
                .toList();
    }

    // ==========================================
    // 3. RETRIEVE REDEMPTION BY ID
    // ==========================================

    @Transactional(readOnly = true)
    public RewardRedemptionResponse getMyRedemptionById(
            String customerEmail,
            String redemptionId
    ) {

        validateCustomer(customerEmail);

        if (redemptionId == null || redemptionId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Redemption ID is required"
            );
        }

        RewardRedemption redemption = redemptionRepository
                .findByIdAndCustomerEmail(
                        redemptionId,
                        customerEmail
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reward redemption not found"
                ));

        return RewardRedemptionResponse.from(redemption);
    }

    // ==========================================
    // 4. IDEMPOTENCY VALIDATION
    // ==========================================

    private RewardRedemptionResponse validateExisting(
            RewardRedemption existing,
            RewardRedemptionRequest request
    ) {

        boolean sameRequest =
                existing.getPoints() == request.points()
                        && existing.getRedemptionType()
                        .equals(request.redemptionType());

        if (!sameRequest) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Idempotency key already used for different redemption details"
            );
        }

        return RewardRedemptionResponse.from(existing);
    }

    // ==========================================
    // 5. CUSTOMER VALIDATION
    // ==========================================

    private void validateCustomer(String customerEmail) {

        if (customerEmail == null || customerEmail.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated customer identity is required"
            );
        }
    }

    // ==========================================
    // 6. REQUEST VALIDATION
    // ==========================================

    private void validateRequest(RewardRedemptionRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Redemption request is required"
            );
        }

        if (request.points() < 1 || request.points() > 1000000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Redemption points must be between 1 and 1000000"
            );
        }

        if (!"CASHBACK".equals(request.redemptionType())
                && !"VOUCHER".equals(request.redemptionType())
                && !"GIFT_CARD".equals(request.redemptionType())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported redemption type"
            );
        }

        if (request.idempotencyKey() == null
                || request.idempotencyKey().length() < 8
                || request.idempotencyKey().length() > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid redemption idempotency key"
            );
        }
    }
}