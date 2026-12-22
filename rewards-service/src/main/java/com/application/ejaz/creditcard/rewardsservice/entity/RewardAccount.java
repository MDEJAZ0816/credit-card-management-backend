package com.application.ejaz.creditcard.rewardsservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.util.UUID;

@Entity
@Table(name = "reward_accounts", uniqueConstraints = @UniqueConstraint(columnNames = "card_id"))
@Getter @NoArgsConstructor
public class RewardAccount {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false, length = 255) private String owner;
    @Column(name = "card_id", nullable = false, length = 36) private String cardId;
    @Version private Long version;

    public RewardAccount(String owner, String cardId) {
        id = UUID.randomUUID().toString();
        this.owner = owner;
        this.cardId = cardId;
    }
}
