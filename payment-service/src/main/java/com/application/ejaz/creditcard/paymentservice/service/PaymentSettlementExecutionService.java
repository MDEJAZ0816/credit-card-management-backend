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
            LoggerFactory.getLogger(
                    PaymentSettlementExecutionService.class
            );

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

    // ==========================================
    // 1. PREPARED -> CAPTURE_PENDING
    // ==========================================

    public PaymentSettlement markCapturePending(String paymentId) {

        return transactionTemplate.execute(status -> {

            PaymentSettlement settlement = findSettlement(paymentId);
            Payment payment = findPayment(paymentId);

            validatePaymentAndSettlement(payment, settlement);

            if (!"SUCCESS".equals(settlement.getProcessingOutcome())) {
                throw conflict(
                        "Processing outcome must be SUCCESS"
                );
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

    // ==========================================
    // 2. VALIDATE CAPTURE READINESS
    // ==========================================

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

        validateReservationMatchesPayment(
                payment,
                settlement,
                reservation
        );

        if (!"RESERVED".equals(reservation.status())) {
            throw conflict("Reservation must be RESERVED");
        }

        return settlement;
    }

    // ==========================================
    // 3. EXECUTE CREDIT CAPTURE
    // ==========================================

    public PaymentSettlement executeCapture(String paymentId) {

        PaymentSettlement readySettlement =
                validateCaptureReadiness(paymentId);

        String transactionId = readySettlement.getTransactionId();

        Integer claimedRows = transactionTemplate.execute(status ->
                settlementRepository.claimCapture(
                        paymentId,
                        LocalDateTime.now()
                )
        );

        if (claimedRows == null || claimedRows != 1) {

            logger.warn(
                    "Capture claim rejected for paymentId={}",
                    paymentId
            );

            throw conflict(
                    "Settlement is already being captured or is no longer eligible"
            );
        }

        logger.info(
                "Settlement claimed for capture: paymentId={}, transactionId={}",
                paymentId,
                transactionId
        );

        try {

            creditCaptureClient.captureCredit(transactionId);

            logger.info(
                    "Limit Service capture request returned for paymentId={}",
                    paymentId
            );

        } catch (Exception ex) {

            logger.warn(
                    "Capture failed: paymentId={}, errorType={}, message={}",
                    paymentId,
                    ex.getClass().getSimpleName(),
                    ex.getMessage()
            );

            markReconciliationRequired(paymentId);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Capture outcome requires reconciliation",
                    ex
            );
        }

        try {

            return reconcileCapture(paymentId);

        } catch (Exception ex) {

            logger.warn(
                    "Post-capture reconciliation failed: paymentId={}, errorType={}",
                    paymentId,
                    ex.getClass().getSimpleName()
            );

            markReconciliationRequired(paymentId);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Capture verification requires reconciliation",
                    ex
            );
        }
    }

    // ==========================================
    // 4. RECONCILE CAPTURE
    // ==========================================

    public PaymentSettlement reconcileCapture(String paymentId) {

        PaymentSettlement settlement = findSettlement(paymentId);
        Payment payment = findPayment(paymentId);

        validatePaymentAndSettlement(payment, settlement);

        if (!"SUCCESS".equals(settlement.getProcessingOutcome())) {
            throw conflict("Processing outcome must be SUCCESS");
        }

        String settlementStatus = settlement.getStatus();

        if (!"CAPTURE_PENDING".equals(settlementStatus)
                && !"CAPTURE_IN_PROGRESS".equals(settlementStatus)
                && !"RECONCILIATION_REQUIRED".equals(settlementStatus)
                && !"CAPTURED".equals(settlementStatus)) {

            throw conflict(
                    "Settlement is not eligible for capture reconciliation"
            );
        }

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
                "Capture reconciliation: paymentId={}, settlementStatus={}, reservationStatus={}",
                paymentId,
                settlementStatus,
                reservationStatus
        );

        if ("CAPTURED".equals(reservationStatus)) {

            return transactionTemplate.execute(status -> {

                PaymentSettlement current = findSettlement(paymentId);

                if (!"CAPTURE_PENDING".equals(current.getStatus())
                        && !"CAPTURE_IN_PROGRESS".equals(current.getStatus())
                        && !"RECONCILIATION_REQUIRED".equals(current.getStatus())
                        && !"CAPTURED".equals(current.getStatus())) {

                    throw conflict(
                            "Settlement state changed during reconciliation"
                    );
                }

                if ("CAPTURED".equals(current.getStatus())) {
                    return current;
                }

                current.setStatus("CAPTURED");

                if (current.getCompletedAt() == null) {
                    current.setCompletedAt(LocalDateTime.now());
                }

                return settlementRepository.saveAndFlush(current);
            });
        }

        if ("RESERVED".equals(reservationStatus)) {

            logger.info(
                    "Reservation remains RESERVED for paymentId={}",
                    paymentId
            );

            return settlement;
        }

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

    // ==========================================
    // 5. CONTROLLED CAPTURE RECOVERY
    // ==========================================

    // This method is intentionally not exposed through a controller.
    //
    // The caller must be an authorized operator workflow that has
    // independently verified the previous capture failed BEFORE
    // dispatching any request to Limit Service.
    //
    // confirmedPreDispatchFailure is an operator attestation,
    // not automatic proof. Do not set it based only on RESERVED.
    //
    // This method NEVER calls the capture endpoint.
    public PaymentSettlement recoverCaptureAfterVerifiedFailure(
            String paymentId,
            boolean confirmedPreDispatchFailure,
            String incidentReference
    ) {

        if (!confirmedPreDispatchFailure) {
            throw conflict(
                    "Pre-dispatch failure confirmation is required"
            );
        }

        if (incidentReference == null
                || incidentReference.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Recovery incident reference is required"
            );
        }

        PaymentSettlement settlement = findSettlement(paymentId);
        Payment payment = findPayment(paymentId);

        validatePaymentAndSettlement(payment, settlement);

        if (!"RECONCILIATION_REQUIRED".equals(settlement.getStatus())) {
            throw conflict(
                    "Settlement must be RECONCILIATION_REQUIRED"
            );
        }

        if (!"SUCCESS".equals(settlement.getProcessingOutcome())) {
            throw conflict(
                    "Processing outcome must be SUCCESS"
            );
        }

        if (settlement.getVersion() == null) {
            throw conflict(
                    "Settlement version is missing"
            );
        }

        // Verify actual reservation state before recovery.
        CreditReservationDetailsResponse reservation =
                creditReservationClient.getReservationForReconciliation(
                        settlement.getTransactionId()
                );

        validateReservationMatchesPayment(
                payment,
                settlement,
                reservation
        );

        if (!"RESERVED".equals(reservation.status())) {
            throw conflict(
                    "Reservation must be RESERVED for pre-dispatch recovery"
            );
        }

        // Revalidate payment and settlement in a local transaction.
        // The conditional update also checks the previously read version.
        Integer updatedRows = transactionTemplate.execute(status -> {

            Payment currentPayment = findPayment(paymentId);
            PaymentSettlement currentSettlement =
                    findSettlement(paymentId);

            validatePaymentAndSettlement(
                    currentPayment,
                    currentSettlement
            );

            if (!"RECONCILIATION_REQUIRED".equals(
                    currentSettlement.getStatus())) {
                throw conflict(
                        "Settlement state changed during recovery"
                );
            }

            if (!"SUCCESS".equals(
                    currentSettlement.getProcessingOutcome())) {
                throw conflict(
                        "Processing outcome changed during recovery"
                );
            }

            return settlementRepository
                    .restoreCapturePendingAfterVerifiedFailure(
                            paymentId,
                            settlement.getVersion(),
                            LocalDateTime.now()
                    );
        });

        if (updatedRows == null || updatedRows != 1) {
            throw conflict(
                    "Settlement recovery rejected due to concurrent modification"
            );
        }

        logger.warn(
                "Controlled capture recovery completed: paymentId={}, incidentReference={}",
                paymentId,
                incidentReference
        );

        return findSettlement(paymentId);
    }

    // ==========================================
    // 6. VALIDATE RESERVATION DETAILS
    // ==========================================

    private void validateReservationMatchesPayment(
            Payment payment,
            PaymentSettlement settlement,
            CreditReservationDetailsResponse reservation
    ) {

        if (reservation == null
                || reservation.id() == null
                || reservation.transactionId() == null
                || reservation.cardId() == null
                || reservation.customerEmail() == null
                || reservation.amount() == null) {

            throw conflict("Reservation response is incomplete");
        }

        boolean matches =
                settlement.getReservationId().equals(reservation.id())
                        && payment.getTransactionId()
                        .equals(reservation.transactionId())
                        && payment.getCardId()
                        .equals(reservation.cardId())
                        && payment.getCustomerEmail()
                        .equals(reservation.customerEmail())
                        && payment.getAmount()
                        .compareTo(reservation.amount()) == 0;

        if (!matches) {
            throw conflict(
                    "Reservation details do not match payment settlement"
            );
        }
    }

    // ==========================================
    // 7. MARK RECONCILIATION REQUIRED
    // ==========================================

    private PaymentSettlement markReconciliationRequired(String paymentId) {

        return transactionTemplate.execute(status -> {

            PaymentSettlement settlement = findSettlement(paymentId);

            if ("CAPTURED".equals(settlement.getStatus())
                    || "RELEASED".equals(settlement.getStatus())) {
                return settlement;
            }

            if (!"CAPTURE_PENDING".equals(settlement.getStatus())
                    && !"CAPTURE_IN_PROGRESS".equals(settlement.getStatus())
                    && !"RECONCILIATION_REQUIRED".equals(
                    settlement.getStatus())) {

                throw conflict(
                        "Settlement cannot be marked for capture reconciliation"
                );
            }

            if ("RECONCILIATION_REQUIRED".equals(
                    settlement.getStatus())) {
                return settlement;
            }

            settlement.setStatus("RECONCILIATION_REQUIRED");
            settlement.setLastAttemptAt(LocalDateTime.now());

            return settlementRepository.saveAndFlush(settlement);
        });
    }

    // ==========================================
    // 8. VALIDATE PAYMENT RELATIONSHIP
    // ==========================================

    private void validatePaymentAndSettlement(
            Payment payment,
            PaymentSettlement settlement
    ) {

        if (!"PENDING".equals(payment.getStatus())) {
            throw conflict("Payment must be PENDING");
        }

        if (!payment.getTransactionId()
                .equals(settlement.getTransactionId())) {
            throw conflict(
                    "Payment and settlement transaction mismatch"
            );
        }

        if (!payment.getId().equals(settlement.getPaymentId())) {
            throw conflict(
                    "Settlement belongs to another payment"
            );
        }
    }

    // ==========================================
    // 9. FIND PAYMENT
    // ==========================================

    private Payment findPayment(String paymentId) {

        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));
    }

    // ==========================================
    // 10. FIND SETTLEMENT
    // ==========================================

    private PaymentSettlement findSettlement(String paymentId) {

        return settlementRepository.findByPaymentId(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Settlement not found"
                ));
    }

    // ==========================================
    // 11. CONFLICT HELPER
    // ==========================================

    private ResponseStatusException conflict(String message) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }
}