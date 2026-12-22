package com.application.ejaz.creditcard.notificationservice.service;

import com.application.ejaz.creditcard.notificationservice.dto.NotificationDtos.*;
import com.application.ejaz.creditcard.notificationservice.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:notifications;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
@ActiveProfiles("local")
class NotificationPersistenceTest {
    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");
    @Autowired private NotificationSimulationService simulations;
    @Autowired private NotificationService notifications;
    @MockitoBean private Clock clock;

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenReturn(START);
    }

    @Test
    void retryWaitsAndIdempotentSuccessCanBeMarkedRead() {
        String owner = "read@example.test";
        CreateRequest request = new CreateRequest(UUID.randomUUID(), NotificationTemplate.FRAUD_ALERT_RAISED, Channel.IN_APP);
        CommandResponse created = simulations.create(owner, "create", request);
        assertEquals(created, simulations.create(owner, "create", request));
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.create(owner, "create-other", request)).getStatusCode());
        UUID id = UUID.fromString(created.id());
        CommandResponse failed = simulations.attempt(owner, "failure", id, SimulatedOutcome.RETRYABLE_FAILURE);
        assertEquals("RETRY_PENDING", failed.status());
        assertEquals(START.plusSeconds(30), notifications.detail(owner, id).nextAttemptAt());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.attempt(owner, "early", id, SimulatedOutcome.SUCCESS)).getStatusCode());
        when(clock.instant()).thenReturn(START.plusSeconds(30));
        CommandResponse sent = simulations.attempt(owner, "success", id, SimulatedOutcome.SUCCESS);
        assertEquals(sent, simulations.attempt(owner, "success", id, SimulatedOutcome.SUCCESS));
        assertEquals(NotificationStatus.SIMULATED_DELIVERED, notifications.detail(owner, id).status());
        assertEquals(2, notifications.attempts(owner, id, 0, 20).getTotalElements());
        assertTrue(notifications.attempts(owner, id, 0, 20).getContent().stream()
                .anyMatch(a -> a.simulatedReference() != null && a.simulatedReference().startsWith("SIM-")));
        simulations.markRead(owner, "read", id);
        assertEquals(START.plusSeconds(30), notifications.detail(owner, id).readAt());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> notifications.detail("other@example.test", id)).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> notifications.attempts("other@example.test", id, 0, 20)).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> simulations.markRead("other@example.test", "other-read", id)).getStatusCode());
    }

    @Test
    void externalChannelIsSuppressedIfPreferenceIsRevokedBeforeAttempt() {
        String owner = "preference@example.test";
        assertFalse(notifications.preferences(owner).emailEnabled());
        simulations.preferences(owner, "enable", new PreferenceRequest(true, false));
        UUID id = UUID.fromString(simulations.create(owner, "email",
                new CreateRequest(UUID.randomUUID(), NotificationTemplate.PAYMENT_STATUS_CHANGED, Channel.EMAIL)).id());
        simulations.preferences(owner, "disable", new PreferenceRequest(false, false));
        assertEquals("SUPPRESSED", simulations.attempt(owner, "attempt", id, SimulatedOutcome.SUCCESS).status());
        AttemptResponse attempt = notifications.attempts(owner, id, 0, 20).getContent().get(0);
        assertEquals(AttemptOutcome.SUPPRESSED_BY_PREFERENCE, attempt.outcome());
        assertNull(attempt.simulatedReference());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.attempt(owner, "again", id, SimulatedOutcome.SUCCESS)).getStatusCode());
    }

    @Test
    void disabledChannelStartsSuppressedAndKeysCannotBeReusedWithDifferentInput() {
        String owner = "disabled@example.test";
        UUID event = UUID.randomUUID();
        CreateRequest sms = new CreateRequest(event, NotificationTemplate.REWARD_UPDATED, Channel.SMS);
        CommandResponse created = simulations.create(owner, "event", sms);
        assertEquals("SUPPRESSED", created.status());
        UUID id = UUID.fromString(created.id());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.attempt(owner, "attempt", id, SimulatedOutcome.SUCCESS)).getStatusCode());
        assertEquals(0, notifications.attempts(owner, id, 0, 20).getTotalElements());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.create(owner, "event",
                        new CreateRequest(event, NotificationTemplate.REWARD_UPDATED, Channel.EMAIL))).getStatusCode());
    }

    @Test
    void retryableFailuresAreBoundedAndDoNotCreateFakeSuccess() {
        String owner = "deadletter@example.test";
        UUID id = UUID.fromString(simulations.create(owner, "create",
                new CreateRequest(UUID.randomUUID(), NotificationTemplate.STATEMENT_PUBLISHED, Channel.IN_APP)).id());
        simulations.attempt(owner, "first", id, SimulatedOutcome.RETRYABLE_FAILURE);
        when(clock.instant()).thenReturn(START.plusSeconds(30));
        simulations.attempt(owner, "second", id, SimulatedOutcome.RETRYABLE_FAILURE);
        assertEquals(START.plusSeconds(90), notifications.detail(owner, id).nextAttemptAt());
        when(clock.instant()).thenReturn(START.plusSeconds(90));
        assertEquals("DEAD_LETTER", simulations.attempt(owner, "third", id, SimulatedOutcome.RETRYABLE_FAILURE).status());
        assertEquals(3, notifications.detail(owner, id).attemptCount());
        assertNull(notifications.detail(owner, id).nextAttemptAt());
        assertTrue(notifications.attempts(owner, id, 0, 20).getContent().stream()
                .allMatch(a -> a.simulatedReference() == null));
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.attempt(owner, "fourth", id, SimulatedOutcome.SUCCESS)).getStatusCode());
    }
}
