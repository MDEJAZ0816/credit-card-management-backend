package com.application.ejaz.creditcard.transactionservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "card_transactions")
@Getter @NoArgsConstructor
public class CardTransaction {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false, length = 255) private String owner;
    @Column(name = "card_id", nullable = false, length = 36) private String cardId;
    @Column(nullable = false, length = 100) private String merchant;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 3) private String currency;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private TransactionStatus status;
    @Column(name = "authorization_reference", nullable = false, length = 64) private String authorizationReference;
    @Column(name = "clearing_reference", length = 64) private String clearingReference;
    @Column(name = "ledger_reference", length = 64) private String ledgerReference;
    @Column(name = "authorized_at", nullable = false) private Instant authorizedAt;
    @Column(name = "posted_at") private Instant postedAt;
    @Version private long version;

    public static CardTransaction simulate(String owner, String cardId, String merchant, BigDecimal amount, String currency) {
        CardTransaction tx = new CardTransaction();
        tx.id = UUID.randomUUID().toString();
        tx.owner = owner;
        tx.cardId = cardId;
        tx.merchant = merchant;
        tx.amount = amount;
        tx.currency = currency;
        tx.status = TransactionStatus.AUTHORIZED_PENDING;
        tx.authorizationReference = "sim-auth-" + UUID.randomUUID();
        tx.authorizedAt = Instant.now();
        return tx;
    }

    public void post() {
        status = TransactionStatus.POSTED;
        clearingReference = "sim-clear-" + UUID.randomUUID();
        ledgerReference = "sim-ledger-" + UUID.randomUUID();
        postedAt = Instant.now();
    }

    public void reverse() {
        status = TransactionStatus.REVERSED;
    }
}
