package com.application.ejaz.creditcard.rewardservice.repository;

import com.application.ejaz.creditcard.rewardservice.entity.RewardAccount;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import java.util.Optional;

@Repository
public interface RewardAccountRepository
        extends JpaRepository<RewardAccount, String> {

    // 1. Find the reward account belonging to a customer
    Optional<RewardAccount> findByCustomerEmail(
            String customerEmail
    );

    // 2. Check whether the customer already has a reward account
    boolean existsByCustomerEmail(
            String customerEmail
    );

    // 3. Find an active reward account
    Optional<RewardAccount> findByCustomerEmailAndStatus(
            String customerEmail,
            String status
    );

    // 4. Lock the account during points-changing operations
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT account
            FROM RewardAccount account
            WHERE account.customerEmail = :customerEmail
            """)
    Optional<RewardAccount> findByCustomerEmailForUpdate(
            @Param("customerEmail") String customerEmail
    );
}