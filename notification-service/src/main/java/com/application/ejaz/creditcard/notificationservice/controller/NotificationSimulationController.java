package com.application.ejaz.creditcard.notificationservice.controller;

import com.application.ejaz.creditcard.notificationservice.dto.NotificationDtos.*;
import com.application.ejaz.creditcard.notificationservice.service.NotificationSimulationService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@Profile("local")
@RequestMapping("/api/notifications")
public class NotificationSimulationController {
    private final NotificationSimulationService simulations;

    public NotificationSimulationController(NotificationSimulationService simulations) { this.simulations = simulations; }

    @PutMapping("/preferences")
    public CommandResponse preferences(Authentication auth, @RequestHeader("Idempotency-Key") String key,
                                       @Valid @RequestBody PreferenceRequest request) {
        return simulations.preferences(auth.getName(), key, request);
    }

    @PostMapping("/simulations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CommandResponse create(Authentication auth, @RequestHeader("Idempotency-Key") String key,
                                  @Valid @RequestBody CreateRequest request) {
        return simulations.create(auth.getName(), key, request);
    }

    @PostMapping("/simulations/{id}/attempts")
    public CommandResponse attempt(Authentication auth, @PathVariable UUID id, @RequestHeader("Idempotency-Key") String key,
                                   @Valid @RequestBody AttemptRequest request) {
        return simulations.attempt(auth.getName(), key, id, request.outcome());
    }

    @PostMapping("/{id}/read")
    public CommandResponse markRead(Authentication auth, @PathVariable UUID id, @RequestHeader("Idempotency-Key") String key) {
        return simulations.markRead(auth.getName(), key, id);
    }
}
