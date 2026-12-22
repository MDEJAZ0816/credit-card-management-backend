package com.application.ejaz.creditcard.rewardsservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.util.UUID;

@Entity
@Table(name = "reward_commands", uniqueConstraints = @UniqueConstraint(columnNames = {"owner", "request_key"}))
@Getter @NoArgsConstructor
public class RewardCommand {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false, length = 255) private String owner;
    @Column(name = "request_key", nullable = false, length = 128) private String requestKey;
    @Column(nullable = false, length = 32) private String operation;
    @Column(nullable = false, length = 256) private String fingerprint;
    @Column(name = "result_id", nullable = false, length = 36) private String resultId;
    @Column(name = "result_status", nullable = false, length = 24) private String resultStatus;
    @Version private Long version;

    public RewardCommand(String owner, String key, String operation, String fingerprint, String resultId, String resultStatus) {
        id = UUID.randomUUID().toString();
        this.owner = owner;
        this.requestKey = key;
        this.operation = operation;
        this.fingerprint = fingerprint;
        this.resultId = resultId;
        this.resultStatus = resultStatus;
    }
}
