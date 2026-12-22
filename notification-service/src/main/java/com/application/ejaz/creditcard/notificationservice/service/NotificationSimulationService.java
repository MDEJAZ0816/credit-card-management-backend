package com.application.ejaz.creditcard.notificationservice.service;

import com.application.ejaz.creditcard.notificationservice.dto.NotificationDtos.*;
import com.application.ejaz.creditcard.notificationservice.entity.*;
import com.application.ejaz.creditcard.notificationservice.repository.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@Profile("local")
public class NotificationSimulationService {
    private final NotificationRepository notifications;
    private final NotificationAttemptRepository attempts;
    private final NotificationPreferenceRepository preferences;
    private final NotificationCommandRepository commands;
    private final Clock clock;

    public NotificationSimulationService(NotificationRepository notifications, NotificationAttemptRepository attempts,
            NotificationPreferenceRepository preferences, NotificationCommandRepository commands, Clock clock) {
        this.notifications = notifications;
        this.attempts = attempts;
        this.preferences = preferences;
        this.commands = commands;
        this.clock = clock;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommandResponse preferences(String owner, String key, PreferenceRequest request) {
        String fingerprint = request.emailEnabled() + ":" + request.smsEnabled();
        Optional<CommandResponse> replay = replay(owner, key, "PREFERENCES", fingerprint);
        if (replay.isPresent()) return replay.get();
        Optional<NotificationPreference> existing = preferences.lockOwned(owner);
        replay = replay(owner, key, "PREFERENCES", fingerprint);
        if (replay.isPresent()) return replay.get();
        Instant now = clock.instant();
        NotificationPreference preference;
        if (existing.isPresent()) {
            preference = existing.get();
            preference.update(request.emailEnabled(), request.smsEnabled(), now);
        } else {
            preference = preferences.save(new NotificationPreference(owner, request.emailEnabled(), request.smsEnabled(), now));
        }
        return remember(owner, key, "PREFERENCES", fingerprint, preference.getId(), "UPDATED");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommandResponse create(String owner, String key, CreateRequest request) {
        String fingerprint = request.eventId() + ":" + request.template().name() + ":" + request.channel().name();
        Optional<CommandResponse> replay = replay(owner, key, "CREATE", fingerprint);
        if (replay.isPresent()) return replay.get();
        Optional<NotificationPreference> preference = preferences.lockOwned(owner);
        replay = replay(owner, key, "CREATE", fingerprint);
        if (replay.isPresent()) return replay.get();
        if (notifications.existsByOwnerAndEventIdAndChannel(owner, request.eventId().toString(), request.channel())) {
            throw conflict("A notification already exists for this event and channel");
        }
        boolean allowed = allowed(preference, request.channel());
        Notification notification = notifications.save(new Notification(owner, request.eventId().toString(),
                request.template(), request.channel(), allowed, clock.instant()));
        return remember(owner, key, "CREATE", fingerprint, notification.getId(), notification.getStatus().name());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommandResponse attempt(String owner, String key, UUID id, SimulatedOutcome requested) {
        String fingerprint = id + ":" + requested.name();
        Optional<CommandResponse> replay = replay(owner, key, "ATTEMPT", fingerprint);
        if (replay.isPresent()) return replay.get();
        Optional<NotificationPreference> preference = preferences.lockOwned(owner);
        Notification notification = lockOwned(owner, id);
        replay = replay(owner, key, "ATTEMPT", fingerprint);
        if (replay.isPresent()) return replay.get();
        Instant now = clock.instant();
        if (!notification.canAttempt(now)) throw conflict("Notification is not ready for an attempt");
        AttemptOutcome outcome = allowed(preference, notification.getChannel())
                ? AttemptOutcome.valueOf(requested.name()) : AttemptOutcome.SUPPRESSED_BY_PREFERENCE;
        notification.applyAttempt(outcome, now);
        attempts.save(new NotificationAttempt(notification.getId(), notification.getAttemptCount(), outcome, now));
        return remember(owner, key, "ATTEMPT", fingerprint, notification.getId(), notification.getStatus().name());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommandResponse markRead(String owner, String key, UUID id) {
        String fingerprint = id.toString();
        Optional<CommandResponse> replay = replay(owner, key, "READ", fingerprint);
        if (replay.isPresent()) return replay.get();
        Notification notification = lockOwned(owner, id);
        replay = replay(owner, key, "READ", fingerprint);
        if (replay.isPresent()) return replay.get();
        if (notification.getChannel() != Channel.IN_APP || notification.getStatus() != NotificationStatus.SIMULATED_DELIVERED) {
            throw conflict("Only delivered in-app notifications can be marked read");
        }
        notification.markRead(clock.instant());
        return remember(owner, key, "READ", fingerprint, notification.getId(), "READ");
    }

    private Notification lockOwned(String owner, UUID id) {
        return notifications.lockOwned(id.toString(), owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
    }

    private static boolean allowed(Optional<NotificationPreference> preference, Channel channel) {
        return channel == Channel.IN_APP || preference.map(p -> p.allows(channel)).orElse(false);
    }

    private Optional<CommandResponse> replay(String owner, String key, String operation, String fingerprint) {
        if (key == null || !key.matches("[A-Za-z0-9._:-]{1,128}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid idempotency key");
        }
        return commands.findByOwnerAndRequestKey(owner, key).map(command -> {
            if (!operation.equals(command.getOperation()) || !fingerprint.equals(command.getFingerprint())) {
                throw conflict("Idempotency key was already used for a different command");
            }
            return new CommandResponse(command.getResultId(), command.getResultStatus(), true);
        });
    }

    private CommandResponse remember(String owner, String key, String operation, String fingerprint, String id, String status) {
        commands.save(new NotificationCommand(owner, key, operation, fingerprint, id, status));
        return new CommandResponse(id, status, true);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
