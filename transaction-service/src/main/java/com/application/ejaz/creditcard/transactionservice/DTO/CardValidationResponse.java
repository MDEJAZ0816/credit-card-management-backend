package com.application.ejaz.creditcard.transactionservice.DTO;

public record CardValidationResponse(

        String id,
        String cardType,
        String status,
        String maskedCardNumber,
        boolean active

) {

    public boolean isEligibleForTransaction() {

        return "ACTIVE".equals(status) && active;
    }
}