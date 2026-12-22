package com.application.ejaz.creditcard.notificationservice.repository;

import com.application.ejaz.creditcard.notificationservice.entity.NotificationPreference;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, String> {
    Optional<NotificationPreference> findByOwner(String owner);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from NotificationPreference p where p.owner = :owner")
    Optional<NotificationPreference> lockOwned(@Param("owner") String owner);
}
