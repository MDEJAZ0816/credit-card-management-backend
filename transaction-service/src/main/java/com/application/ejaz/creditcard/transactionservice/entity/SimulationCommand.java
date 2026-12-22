package com.application.ejaz.creditcard.transactionservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "transaction_simulation_commands",
        uniqueConstraints = @UniqueConstraint(columnNames = {"owner", "request_key"}))
@Getter @NoArgsConstructor
public class SimulationCommand {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false, length = 255) private String owner;
    @Column(name = "request_key", nullable = false, length = 128) private String requestKey;
    @Column(nullable = false, length = 16) private String operation;
    @Column(name = "transaction_id", nullable = false, length = 36) private String transactionId;
    @Column(name = "card_id", nullable = false, length = 36) private String cardId;
    @Column(nullable = false, length = 100) private String merchant;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 3) private String currency;
    @Enumerated(EnumType.STRING) @Column(name = "result_status", nullable = false, length = 32)
    private TransactionStatus resultStatus;

    public SimulationCommand(String owner, String key, String operation, CardTransaction transaction) {
        id = UUID.randomUUID().toString();
        this.owner = owner;
        requestKey = key;
        this.operation = operation;
        transactionId = transaction.getId();
        cardId = transaction.getCardId();
        merchant = transaction.getMerchant();
        amount = transaction.getAmount();
        currency = transaction.getCurrency();
        resultStatus = transaction.getStatus();
    }
}
