package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.client.CreditCaptureClient;
import com.application.ejaz.creditcard.paymentservice.client.CreditReservationClient;
import com.application.ejaz.creditcard.paymentservice.DTO.CreditReservationDetailsResponse;
import com.application.ejaz.creditcard.paymentservice.entity.Payment;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentSettlement;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentRepository;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentSettlementRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class PaymentSettlementExecutionService {

    private static final Logger logger =
            LoggerFactory.getLogger(PaymentSettlementExecutionService.class);

    private final PaymentSettlementRepository settlementRepository;
    private final PaymentRepository paymentRepository;
    private final CreditReservationClient creditReservationClient;
    private final CreditCaptureClient creditCaptureClient;
    private final TransactionTemplate transactionTemplate;

    public PaymentSettlementExecutionService(
            PaymentSettlementRepository settlementRepository,
            PaymentRepository paymentRepository,
            CreditReservationClient creditReservationClient,
            CreditCaptureClient creditCaptureClient,
            TransactionTemplate transactionTemplate
    ) {
        this.settlementRepository = settlementRepository;
        this.paymentRepository = paymentRepository;
        this.creditReservationClient = creditReservationClient;
        this.creditCaptureClient = creditCaptureClient;
        this.transactionTemplate = transactionTemplate;
    }

    // 1. PREPARED -> CAPTURE_PENDING
    public PaymentSettlement markCapturePending(String paymentId) {

        return transactionTemplate.execute(status -> {

            PaymentSettlement settlement = findSettlement(paymentId);
            Payment payment = findPayment(paymentId);

            validatePaymentAndSettlement(payment, settlement);

            if (!"SUCCESS".equals(settlement.getProcessingOutcome())) {
                throw conflict("Processing outcome must be SUCCESS");
            }

            if ("CAPTURE_PENDING".equals(settlement.getStatus())) {
                return settlement;
            }

            if (!"PREPARED".equals(settlement.getStatus())) {
                throw conflict(
                        "Settlement cannot transition to CAPTURE_PENDING"
                );
            }

            settlement.setStatus("CAPTURE_PENDING");
            settlement.setLastAttemptAt(LocalDateTime.now());

            return settlementRepository.saveAndFlush(settlement);
        });
    }

    // 2. Validate readiness without changing balances
    public PaymentSettlement validateCaptureReadiness(String paymentId) {

        PaymentSettlement settlement = findSettlement(paymentId);
        Payment payment = findPayment(paymentId);

        validatePaymentAndSettlement(payment, settlement);

        logger.info(
                "Capture readiness: paymentStatus={}, settlementStatus={}, processingOutcome={}",
                payment.getStatus(),
                settlement.getStatus(),
                settlement.getProcessingOutcome()
        );

        if (!"CAPTURE_PENDING".equals(settlement.getStatus())) {
            throw conflict("Settlement must be CAPTURE_PENDING");
        }

        if (!"SUCCESS".equals(settlement.getProcessingOutcome())) {
            throw conflict("Processing outcome must be SUCCESS");
        }

        CreditReservationDetailsResponse reservation =
                creditReservationClient.validateReservation(payment);

        if (!settlement.getReservationId().equals(reservation.id())) {
            throw conflict("Settlement reservation ID does not match");
        }

        return settlement;
    }

    // 3. Execute credit capture
    // Not exposed through a controller yet
    public PaymentSettlement executeCapture(String paymentId) {

        PaymentSettlement readySettlement =
                validateCaptureReadiness(paymentId);

        String transactionId = readySettlement.getTransactionId();

        // Persist attempt before remote call
        transactionTemplate.executeWithoutResult(status -> {

            PaymentSettlement settlement = findSettlement(paymentId);

            if (!"CAPTURE_PENDING".equals(settlement.getStatus())) {
                throw conflict("Settlement is no longer capture pending");
            }

            settlement.setLastAttemptAt(LocalDateTime.now());
            settlementRepository.saveAndFlush(settlement);
        });

        try {

            creditCaptureClient.captureCredit(transactionId);

            logger.info(
                    "Credit capture request returned successfully for paymentId={}",
                    paymentId
            );

        } catch (Exception ex) {

            logger.warn(
                    "Capture outcome uncertain for paymentId={}, errorType={}",
                    paymentId,
                    ex.getClass().getSimpleName()
            );

            markReconciliationRequired(paymentId);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Capture outcome requires reconciliation",
                    ex
            );
        }

        // Never assume capture from HTTP success alone.
        return markReconciliationRequired(paymentId);
    }

    // 4. NEW: Reconcile capture using actual reservation state
    public PaymentSettlement reconcileCapture(String paymentId) {

        PaymentSettlement settlement = findSettlement(paymentId);
        Payment payment = findPayment(paymentId);

        validatePaymentAndSettlement(payment, settlement);

        if (!"SUCCESS".equals(settlement.getProcessingOutcome())) {
            throw conflict("Processing outcome must be SUCCESS");
        }

        if (!"CAPTURE_PENDING".equals(settlement.getStatus())
                && !"RECONCILIATION_REQUIRED".equals(settlement.getStatus())
                && !"CAPTURED".equals(settlement.getStatus())) {

            throw conflict("Settlement is not eligible for capture reconciliation");
        }

        // Read the actual reservation state from Limit Service
        CreditReservationDetailsResponse reservation =
                creditReservationClient.getReservationForReconciliation(
                        settlement.getTransactionId()
                );

        validateReservationMatchesPayment(
                payment,
                settlement,
                reservation
        );

        String reservationStatus = reservation.status();

        logger.info(
                "Capture reconciliation: paymentId={}, reservationStatus={}",
                paymentId,
                reservationStatus
        );

        // Credit capture is confirmed
        if ("CAPTURED".equals(reservationStatus)) {

            return transactionTemplate.execute(status -> {

                PaymentSettlement current = findSettlement(paymentId);

                if (!"CAPTURE_PENDING".equals(current.getStatus())
                        && !"RECONCILIATION_REQUIRED".equals(current.getStatus())
                        && !"CAPTURED".equals(current.getStatus())) {
                    throw conflict("Settlement state changed during reconciliation");
                }

                current.setStatus("CAPTURED");

                if (current.getCompletedAt() == null) {
                    current.setCompletedAt(LocalDateTime.now());
                }

                return settlementRepository.saveAndFlush(current);
            });
        }

        // Capture has not happened
        if ("RESERVED".equals(reservationStatus)) {

            logger.info(
                    "Reservation remains RESERVED for paymentId={}",
                    paymentId
            );

            // Keep the settlement pending for investigation.
            // Do not automatically retry capture.
            return settlement;
        }

        // Credit was released instead of captured
        if ("RELEASED".equals(reservationStatus)) {

            markReconciliationRequired(paymentId);

            throw conflict(
                    "Reservation was RELEASED; capture cannot be confirmed"
            );
        }

        markReconciliationRequired(paymentId);

        throw conflict(
                "Unexpected reservation status during reconciliation"
        );
    }

    // 5. Verify reservation belongs to this payment and settlement
    private void validateReservationMatchesPayment(
            Payment payment,
            PaymentSettlement settlement,
            CreditReservationDetailsResponse reservation
    ) {

        boolean matches =
                settlement.getReservationId().equals(reservation.id())
                        && payment.getTransactionId().equals(reservation.transactionId())
                        && payment.getCardId().equals(reservation.cardId())
                        && payment.getCustomerEmail().equals(reservation.customerEmail())
                        && payment.getAmount().compareTo(reservation.amount()) == 0;

        if (!matches) {
            throw conflict(
                    "Reservation details do not match payment settlement"
            );
        }
    }

    // 6. Mark settlement for reconciliation
    private PaymentSettlement markReconciliationRequired(String paymentId) {

        return transactionTemplate.execute(status -> {

            PaymentSettlement settlement = findSettlement(paymentId);

            if ("CAPTURED".equals(settlement.getStatus())
                    || "RELEASED".equals(settlement.getStatus())) {
                throw conflict("Settlement is already finalized");
            }

            settlement.setStatus("RECONCILIATION_REQUIRED");
            settlement.setLastAttemptAt(LocalDateTime.now());

            return settlementRepository.saveAndFlush(settlement);
        });
    }

    // 7. Validate payment and settlement relationship
    private void validatePaymentAndSettlement(
            Payment payment,
            PaymentSettlement settlement
    ) {

        if (!"PENDING".equals(payment.getStatus())) {
            throw conflict("Payment must be PENDING");
        }

        if (!payment.getTransactionId()
                .equals(settlement.getTransactionId())) {
            throw conflict("Payment and settlement transaction mismatch");
        }

        if (!payment.getId().equals(settlement.getPaymentId())) {
            throw conflict("Settlement belongs to another payment");
        }
    }

    private Payment findPayment(String paymentId) {

        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));
    }

    private PaymentSettlement findSettlement(String paymentId) {

        return settlementRepository.findByPaymentId(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Settlement not found"
                ));
    }

    private ResponseStatusException conflict(String message) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }
}