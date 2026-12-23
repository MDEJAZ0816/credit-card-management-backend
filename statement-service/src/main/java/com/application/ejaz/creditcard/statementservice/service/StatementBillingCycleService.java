package com.application.ejaz.creditcard.statementservice.service;

import com.application.ejaz.creditcard.statementservice.DTO.StatementGenerationRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@Service
public class StatementBillingCycleService {

    private final int billingCycleDay;
    private final int paymentDueDays;

    public StatementBillingCycleService(
            @Value("${app.statement.billing-cycle-day}") int billingCycleDay,
            @Value("${app.statement.payment-due-days}") int paymentDueDays
    ) {

        if (billingCycleDay < 1 || billingCycleDay > 28) {
            throw new IllegalArgumentException(
                    "Billing cycle day must be between 1 and 28"
            );
        }

        if (paymentDueDays < 1 || paymentDueDays > 60) {
            throw new IllegalArgumentException(
                    "Payment due days must be between 1 and 60"
            );
        }

        this.billingCycleDay = billingCycleDay;
        this.paymentDueDays = paymentDueDays;
    }

    // Validate the requested billing period.
    public void validateBillingCycle(
            StatementGenerationRequest request
    ) {

        if (request == null
                || request.cardId() == null
                || request.cardId().isBlank()
                || request.cycleStartDate() == null
                || request.cycleEndDate() == null) {

            throw badRequest(
                    "Valid card ID and billing cycle dates are required"
            );
        }

        LocalDate startDate = request.cycleStartDate();
        LocalDate endDate = request.cycleEndDate();

        // Start must not be after end.
        if (startDate.isAfter(endDate)) {
            throw badRequest(
                    "Cycle start date cannot be after cycle end date"
            );
        }

        // Cycle must begin on the configured billing day.
        if (startDate.getDayOfMonth() != billingCycleDay) {
            throw badRequest(
                    "Cycle must start on the configured billing day"
            );
        }

        // Calculate expected end date.
        LocalDate expectedEndDate =
                startDate.plusMonths(1).minusDays(1);

        if (!endDate.equals(expectedEndDate)) {
            throw badRequest(
                    "Billing cycle must cover exactly one configured cycle"
            );
        }

        // Prevent generating statements for incomplete cycles.
        if (!endDate.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Billing cycle has not closed yet"
            );
        }
    }

    // Calculate statement generation date.
    public LocalDate calculateStatementDate(
            LocalDate cycleEndDate
    ) {

        if (cycleEndDate == null) {
            throw badRequest("Cycle end date is required");
        }

        return cycleEndDate;
    }

    // Calculate payment due date.
    public LocalDate calculatePaymentDueDate(
            LocalDate statementDate
    ) {

        if (statementDate == null) {
            throw badRequest("Statement date is required");
        }

        return statementDate.plusDays(paymentDueDays);
    }

    private ResponseStatusException badRequest(String message) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}