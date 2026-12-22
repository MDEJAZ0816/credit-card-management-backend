package com.application.ejaz.creditcard.limitservice.DTO;

import com.application.ejaz.creditcard.limitservice.entity.CreditReservation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreditReservationResponse(

        String id,
        String transactionId,
        String cardId,
        String customerEmail,
        BigDecimal amount,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static CreditReservationResponse from(
            CreditReservation reservation
    ) {

        return new CreditReservationResponse(
                reservation.getId(),
                reservation.getTransactionId(),
                reservation.getCardId(),
                reservation.getCustomerEmail(),
                reservation.getAmount(),
                reservation.getStatus(),
                reservation.getCreatedAt(),
                reservation.getUpdatedAt()
        );
    }
}
