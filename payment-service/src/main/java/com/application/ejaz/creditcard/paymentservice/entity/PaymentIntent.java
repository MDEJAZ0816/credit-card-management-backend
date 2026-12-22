package com.application.ejaz.creditcard.paymentservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "payment_intents", uniqueConstraints = @UniqueConstraint(columnNames = {"owner", "idempotency_key"}))
@Getter @NoArgsConstructor
public class PaymentIntent {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false, length = 255) private String owner;
    @Column(name = "card_id", nullable = false, length = 36) private String cardId;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 3) private String currency;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private SimulationScenario scenario;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private PaymentStatus status;
    @Column(name = "idempotency_key", nullable = false, length = 128) private String idempotencyKey;
    @Column(name = "provider_reference", nullable = false, length = 64) private String providerReference;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Version private Long version;

    public static PaymentIntent simulated(String owner, String key, String cardId, BigDecimal amount,
                                          String currency, SimulationScenario scenario) {
        PaymentIntent payment = new PaymentIntent();
        payment.id = UUID.randomUUID().toString();
        payment.owner = owner;
        payment.idempotencyKey = key;
        payment.cardId = cardId;
        payment.amount = amount;
        payment.currency = currency;
        payment.scenario = scenario;
        payment.status = switch (scenario) {
            case SUCCESS -> PaymentStatus.SUCCEEDED;
            case DECLINE -> PaymentStatus.FAILED;
            case TIMEOUT_THEN_SUCCESS -> PaymentStatus.PENDING;
        };
        payment.providerReference = "sim-" + UUID.randomUUID();
        payment.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        payment.updatedAt = payment.createdAt;
        return payment;
    }

    public void reconcileSimulatedTimeout() {
        if (status != PaymentStatus.PENDING || scenario != SimulationScenario.TIMEOUT_THEN_SUCCESS) {
            throw new IllegalStateException("Payment is not awaiting reconciliation");
        }
        status = PaymentStatus.SUCCEEDED;
        updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
