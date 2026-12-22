package com.application.ejaz.creditcard.rewardsservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import java.util.UUID;

@Entity
@Immutable
@Table(name = "reward_allocations")
@Getter @NoArgsConstructor
public class RewardAllocation {
    @Id @Column(length = 36) private String id;
    @Column(name = "debit_entry_id", nullable = false, length = 36) private String debitEntryId;
    @Column(name = "accrual_entry_id", nullable = false, length = 36) private String accrualEntryId;
    @Column(nullable = false) private long points;
    @Version private Long version;

    public RewardAllocation(String debitEntryId, String accrualEntryId, long points) {
        id = UUID.randomUUID().toString();
        this.debitEntryId = debitEntryId;
        this.accrualEntryId = accrualEntryId;
        this.points = points;
    }
}
