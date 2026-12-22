package com.application.ejaz.creditcard.notificationservice.repository;

import com.application.ejaz.creditcard.notificationservice.entity.NotificationCommand;
import org.springframework.data.repository.Repository;
import java.util.Optional;

public interface NotificationCommandRepository extends Repository<NotificationCommand, String> {
    Optional<NotificationCommand> findByOwnerAndRequestKey(String owner, String requestKey);
    NotificationCommand save(NotificationCommand command);
}
