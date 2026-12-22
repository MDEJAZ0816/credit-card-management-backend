package com.application.ejaz.creditcard.paymentservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_history")
@Getter @NoArgsConstructor
public class PaymentHistory {
    @Id @Column(length = 36) private String id;
    @Column(name = "payment_id", nullable = false, length = 36) private String paymentId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private PaymentStatus status;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;

    public PaymentHistory(PaymentIntent payment) {
        id = UUID.randomUUID().toString();
        paymentId = payment.getId();
        status = payment.getStatus();
        occurredAt = Instant.now();
    }
}
