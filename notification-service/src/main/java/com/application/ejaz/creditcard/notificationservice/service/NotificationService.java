package com.application.ejaz.creditcard.notificationservice.service;

import com.application.ejaz.creditcard.notificationservice.dto.NotificationDtos.*;
import com.application.ejaz.creditcard.notificationservice.entity.Notification;
import com.application.ejaz.creditcard.notificationservice.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final NotificationAttemptRepository attempts;
    private final NotificationPreferenceRepository preferences;

    public NotificationService(NotificationRepository notifications, NotificationAttemptRepository attempts,
                               NotificationPreferenceRepository preferences) {
        this.notifications = notifications;
        this.attempts = attempts;
        this.preferences = preferences;
    }

    @Transactional(readOnly = true)
    public PreferenceResponse preferences(String owner) {
        return preferences.findByOwner(owner)
                .map(p -> new PreferenceResponse(true, p.isEmailEnabled(), p.isSmsEnabled(), p.getUpdatedAt(), true))
                .orElseGet(() -> new PreferenceResponse(true, false, false, null, true));
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(String owner, int page, int size) {
        return notifications.findByOwner(owner, pagination(page, size, "createdAt")).map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public NotificationResponse detail(String owner, UUID id) {
        return NotificationResponse.from(owned(owner, id));
    }

    @Transactional(readOnly = true)
    public Page<AttemptResponse> attempts(String owner, UUID id, int page, int size) {
        Notification notification = owned(owner, id);
        return attempts.findByNotificationId(notification.getId(), pagination(page, size, "occurredAt"))
                .map(AttemptResponse::from);
    }

    private Notification owned(String owner, UUID id) {
        return notifications.findByIdAndOwner(id.toString(), owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
    }

    private static PageRequest pagination(int page, int size, String timestamp) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        }
        return PageRequest.of(page, size, Sort.by(Sort.Order.desc(timestamp), Sort.Order.desc("id")));
    }
}
