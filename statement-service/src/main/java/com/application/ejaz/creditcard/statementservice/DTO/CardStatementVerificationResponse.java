package com.application.ejaz.creditcard.statementservice.DTO;

public record CardStatementVerificationResponse(

        String cardId,
        String customerEmail,
        String cardType,
        String status,
        String maskedCardNumber,
        boolean active

) {
}