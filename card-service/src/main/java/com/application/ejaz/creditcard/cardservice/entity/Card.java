package com.application.ejaz.creditcard.cardservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "cards")
@Getter
@Setter
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // Customer identity from verified JWT
    @Column(nullable = false, length = 100)
    private String customerEmail;

    // Logical reference to Customer Service
    private Long customerId;

    @Column(nullable = false, length = 30)
    private String cardType;

    @Column(nullable = false, length = 30)
    private String status = "REQUESTED";

    // Nullable until the card is issued
    @Column(length = 20)
    private String maskedCardNumber;

    @Column(nullable = false)
    private boolean active = false;

    // Logical reference to Limit Service
    private Long creditLimitId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}