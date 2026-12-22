package com.application.ejaz.creditcard.notificationservice.repository;

import com.application.ejaz.creditcard.notificationservice.entity.NotificationAttempt;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

public interface NotificationAttemptRepository extends Repository<NotificationAttempt, String> {
    NotificationAttempt save(NotificationAttempt attempt);
    Page<NotificationAttempt> findByNotificationId(String notificationId, Pageable pageable);
}
