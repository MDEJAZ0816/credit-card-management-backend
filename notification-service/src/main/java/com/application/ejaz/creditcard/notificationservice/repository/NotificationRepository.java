package com.application.ejaz.creditcard.notificationservice.repository;

import com.application.ejaz.creditcard.notificationservice.entity.Notification;
import com.application.ejaz.creditcard.notificationservice.entity.Channel;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, String> {
    Page<Notification> findByOwner(String owner, Pageable pageable);
    Optional<Notification> findByIdAndOwner(String id, String owner);
    boolean existsByOwnerAndEventIdAndChannel(String owner, String eventId, Channel channel);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from Notification n where n.id = :id and n.owner = :owner")
    Optional<Notification> lockOwned(@Param("id") String id, @Param("owner") String owner);
}
