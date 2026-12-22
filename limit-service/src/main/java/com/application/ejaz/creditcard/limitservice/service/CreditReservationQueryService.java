package com.application.ejaz.creditcard.limitservice.service;

import com.application.ejaz.creditcard.limitservice.entity.CreditReservation;
import com.application.ejaz.creditcard.limitservice.repository.CreditReservationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CreditReservationQueryService {

    private final CreditReservationRepository reservationRepository;

    public CreditReservationQueryService(
            CreditReservationRepository reservationRepository
    ) {
        this.reservationRepository = reservationRepository;
    }

    // Internal lookup only.
    // Caller authorization will be enforced by Spring Security.
    @Transactional(readOnly = true)
    public CreditReservation getReservationByTransactionId(
            String transactionId
    ) {

        if (transactionId == null || transactionId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction ID is required"
            );
        }

        return reservationRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Credit reservation not found"
                ));
    }
}