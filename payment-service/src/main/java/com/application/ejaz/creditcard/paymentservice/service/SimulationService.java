package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.dto.PaymentResponse;
import com.application.ejaz.creditcard.paymentservice.dto.SimulatePaymentRequest;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentHistory;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentIntent;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentStatus;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentHistoryRepository;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("local")
public class SimulationService {
    private final PaymentRepository payments;
    private final PaymentHistoryRepository history;
    private final CardOwnershipClient cards;

    public SimulationService(PaymentRepository payments, PaymentHistoryRepository history, CardOwnershipClient cards) {
        this.payments = payments;
        this.history = history;
        this.cards = cards;
    }

    @Transactional
    public PaymentResponse create(String owner, String key, SimulatePaymentRequest request, String authorization) {
        if (key == null || !key.matches("[A-Za-z0-9._:-]{1,128}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid idempotency key");
        }
        var existing = payments.findByOwnerAndIdempotencyKey(owner, key);
        if (existing.isPresent()) {
            PaymentIntent payment = existing.get();
            if (!payment.getIdempotencyKey().equals(key)
                    || !payment.getCardId().equals(request.cardId().toString())
                    || payment.getAmount().compareTo(request.amount()) != 0
                    || !payment.getCurrency().equals(request.currency()) || payment.getScenario() != request.scenario()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key already used for a different request");
            }
            return PaymentResponse.from(payment);
        }
        cards.requirePayableCard(request.cardId().toString(), authorization);
        PaymentIntent payment = PaymentIntent.simulated(owner, key, request.cardId().toString(),
                request.amount(), request.currency(), request.scenario());
        payments.saveAndFlush(payment);
        history.save(new PaymentHistory(payment));
        return PaymentResponse.from(payment);
    }

    @Transactional
    public PaymentResponse reconcile(String owner, String id) {
        PaymentIntent payment = payments.findOwnedForUpdate(id, owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (payment.getStatus() == PaymentStatus.PENDING) {
            payment.reconcileSimulatedTimeout();
            history.save(new PaymentHistory(payment));
        }
        return PaymentResponse.from(payment);
    }
}
