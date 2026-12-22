package com.application.ejaz.creditcard.rewardsservice.repository;

import com.application.ejaz.creditcard.rewardsservice.dto.AccrualBalance;
import com.application.ejaz.creditcard.rewardsservice.entity.EntryType;
import com.application.ejaz.creditcard.rewardsservice.entity.RewardEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RewardEntryRepository extends Repository<RewardEntry, String> {
    RewardEntry save(RewardEntry entry);
    Optional<RewardEntry> findByIdAndAccountId(String id, String accountId);
    boolean existsByTransactionIdAndType(String transactionId, EntryType type);
    Page<RewardEntry> findByAccountId(String accountId, Pageable pageable);

    @Query("""
        select new com.application.ejaz.creditcard.rewardsservice.dto.AccrualBalance(
            e.id, e.points, coalesce(sum(a.points), 0), e.expiresAt, e.createdAt)
        from RewardEntry e left join RewardAllocation a on a.accrualEntryId = e.id
        where e.accountId = :accountId and e.type = :type
        group by e.id, e.points, e.expiresAt, e.createdAt
        order by e.expiresAt, e.createdAt, e.id
        """)
    List<AccrualBalance> balances(@Param("accountId") String accountId, @Param("type") EntryType type);
}
