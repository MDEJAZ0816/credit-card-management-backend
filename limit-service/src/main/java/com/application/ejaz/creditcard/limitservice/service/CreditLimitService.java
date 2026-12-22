package com.application.ejaz.creditcard.limitservice.service;

import com.application.ejaz.creditcard.limitservice.DTO.CreditLimitRequest;
import com.application.ejaz.creditcard.limitservice.DTO.CreditLimitResponse;
import com.application.ejaz.creditcard.limitservice.entity.CreditLimit;
import com.application.ejaz.creditcard.limitservice.entity.CreditReservation;
import com.application.ejaz.creditcard.limitservice.repository.CreditLimitRepository;
import com.application.ejaz.creditcard.limitservice.repository.CreditReservationRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CreditLimitService {

    private final CreditLimitRepository creditLimitRepository;
    private final CreditReservationRepository reservationRepository;

    public CreditLimitService(
            CreditLimitRepository creditLimitRepository,
            CreditReservationRepository reservationRepository
    ) {
        this.creditLimitRepository = creditLimitRepository;
        this.reservationRepository = reservationRepository;
    }

    // 1. ADMIN ONLY: Assign credit limit
    @Transactional
    public CreditLimitResponse assignCreditLimit(CreditLimitRequest request) {

        if (creditLimitRepository.existsByCardId(request.cardId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Credit limit already assigned to this card"
            );
        }

        CreditLimit creditLimit = new CreditLimit();

        creditLimit.setCardId(request.cardId());
        creditLimit.setCustomerEmail(request.customerEmail());
        creditLimit.setTotalLimit(request.totalLimit());
        creditLimit.setUsedLimit(BigDecimal.ZERO);
        creditLimit.setReservedLimit(BigDecimal.ZERO);
        creditLimit.setAvailableLimit(request.totalLimit());

        try {
            return CreditLimitResponse.from(
                    creditLimitRepository.saveAndFlush(creditLimit)
            );
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Credit limit already assigned",
                    ex
            );
        }
    }

    // 2. CUSTOMER: Get credit limit for owned card
    @Transactional(readOnly = true)
    public CreditLimitResponse getMyCardLimit(
            String customerEmail,
            String cardId
    ) {

        CreditLimit creditLimit = creditLimitRepository
                .findByCardIdAndCustomerEmail(cardId, customerEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Credit limit not found"
                ));

        return CreditLimitResponse.from(creditLimit);
    }

    // 3. CUSTOMER: Get all credit limits
    @Transactional(readOnly = true)
    public List<CreditLimitResponse> getMyCreditLimits(
            String customerEmail
    ) {

        return creditLimitRepository.findByCustomerEmail(customerEmail)
                .stream()
                .map(CreditLimitResponse::from)
                .toList();
    }

    // 4. INTERNAL: Reserve credit for a transaction
    @Transactional
    public CreditLimitResponse reserveCredit(
            String transactionId,
            String cardId,
            String customerEmail,
            BigDecimal amount
    ) {

        validateAmount(amount);

        CreditReservation existing = reservationRepository
                .findByTransactionId(transactionId)
                .orElse(null);

        if (existing != null) {
            validateExistingReservation(
                    existing,
                    cardId,
                    customerEmail,
                    amount
            );

            return getCurrentLimit(cardId);
        }

        CreditLimit creditLimit = findLimit(cardId);

        if (!creditLimit.getCustomerEmail().equals(customerEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Card does not belong to customer"
            );
        }

        if (creditLimit.getAvailableLimit().compareTo(amount) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient available credit"
            );
        }

        creditLimit.setReservedLimit(
                creditLimit.getReservedLimit().add(amount)
        );

        creditLimit.setAvailableLimit(
                creditLimit.getAvailableLimit().subtract(amount)
        );

        CreditReservation reservation = new CreditReservation();

        reservation.setTransactionId(transactionId);
        reservation.setCardId(cardId);
        reservation.setCustomerEmail(customerEmail);
        reservation.setAmount(amount);
        reservation.setStatus("RESERVED");

        reservationRepository.saveAndFlush(reservation);
        creditLimitRepository.saveAndFlush(creditLimit);

        return CreditLimitResponse.from(creditLimit);
    }

    // 5. INTERNAL: Release reserved credit
    @Transactional
    public CreditLimitResponse releaseCredit(String transactionId) {

        CreditReservation reservation = findReservation(transactionId);

        CreditLimit creditLimit = findLimit(reservation.getCardId());

        if ("RELEASED".equals(reservation.getStatus())) {
            return CreditLimitResponse.from(creditLimit);
        }

        if (!"RESERVED".equals(reservation.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only reserved credit can be released"
            );
        }

        BigDecimal amount = reservation.getAmount();

        creditLimit.setReservedLimit(
                creditLimit.getReservedLimit().subtract(amount)
        );

        creditLimit.setAvailableLimit(
                creditLimit.getAvailableLimit().add(amount)
        );

        reservation.setStatus("RELEASED");

        reservationRepository.saveAndFlush(reservation);
        creditLimitRepository.saveAndFlush(creditLimit);

        return CreditLimitResponse.from(creditLimit);
    }

    // 6. INTERNAL: Capture reserved credit after successful processing
    @Transactional
    public CreditLimitResponse captureCredit(String transactionId) {

        CreditReservation reservation = findReservation(transactionId);

        CreditLimit creditLimit = findLimit(reservation.getCardId());

        if ("CAPTURED".equals(reservation.getStatus())) {
            return CreditLimitResponse.from(creditLimit);
        }

        if (!"RESERVED".equals(reservation.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only reserved credit can be captured"
            );
        }

        BigDecimal amount = reservation.getAmount();

        creditLimit.setReservedLimit(
                creditLimit.getReservedLimit().subtract(amount)
        );

        creditLimit.setUsedLimit(
                creditLimit.getUsedLimit().add(amount)
        );

        reservation.setStatus("CAPTURED");

        reservationRepository.saveAndFlush(reservation);
        creditLimitRepository.saveAndFlush(creditLimit);

        return CreditLimitResponse.from(creditLimit);
    }

    // Validate monetary amount
    private void validateAmount(BigDecimal amount) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Amount must be greater than zero"
            );
        }

        if (amount.scale() > 2 || amount.precision() - amount.scale() > 17) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Amount exceeds supported monetary precision"
            );
        }
    }

    // Find credit limit
    private CreditLimit findLimit(String cardId) {

        return creditLimitRepository.findByCardId(cardId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Credit limit not found"
                ));
    }

    // Find reservation
    private CreditReservation findReservation(String transactionId) {

        return reservationRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Credit reservation not found"
                ));
    }

    // Validate retry using an existing reservation
    private void validateExistingReservation(
            CreditReservation reservation,
            String cardId,
            String customerEmail,
            BigDecimal amount
    ) {

        boolean sameRequest =
                reservation.getCardId().equals(cardId)
                        && reservation.getCustomerEmail().equals(customerEmail)
                        && reservation.getAmount().compareTo(amount) == 0;

        if (!sameRequest) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transaction ID already used for different reservation details"
            );
        }

        if (!"RESERVED".equals(reservation.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Reservation has already been finalized"
            );
        }
    }

    // Get current credit limit
    private CreditLimitResponse getCurrentLimit(String cardId) {
        return CreditLimitResponse.from(findLimit(cardId));
    }
}