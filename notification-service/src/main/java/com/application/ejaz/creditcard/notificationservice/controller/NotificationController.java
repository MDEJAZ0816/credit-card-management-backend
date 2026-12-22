package com.application.ejaz.creditcard.notificationservice.controller;

import com.application.ejaz.creditcard.notificationservice.dto.NotificationDtos.*;
import com.application.ejaz.creditcard.notificationservice.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) { this.notifications = notifications; }

    @GetMapping("/preferences")
    public PreferenceResponse preferences(Authentication auth) {
        return notifications.preferences(auth.getName());
    }

    @GetMapping
    public Page<NotificationResponse> list(Authentication auth, @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return notifications.list(auth.getName(), page, size);
    }

    @GetMapping("/{id}")
    public NotificationResponse detail(Authentication auth, @PathVariable UUID id) {
        return notifications.detail(auth.getName(), id);
    }

    @GetMapping("/{id}/attempts")
    public Page<AttemptResponse> attempts(Authentication auth, @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return notifications.attempts(auth.getName(), id, page, size);
    }
}
