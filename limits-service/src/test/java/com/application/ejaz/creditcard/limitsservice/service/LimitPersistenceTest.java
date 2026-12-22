package com.application.ejaz.creditcard.limitsservice.service;

import com.application.ejaz.creditcard.limitsservice.dto.CreateLimitRequest;
import com.application.ejaz.creditcard.limitsservice.dto.DecisionRequest;
import com.application.ejaz.creditcard.limitsservice.dto.InitializeLimitRequest;
import com.application.ejaz.creditcard.limitsservice.entity.ControlType;
import com.application.ejaz.creditcard.limitsservice.entity.RequestStatus;
import com.application.ejaz.creditcard.limitsservice.entity.RequestType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:limits;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
@ActiveProfiles("local")
class LimitPersistenceTest {
    @Autowired private SimulationService simulations;
    @Autowired private LimitService limits;
    @MockitoBean private CardOwnershipClient cards;

    @Test
    void requestsStayPendingUntilDecisionAndOperationsAreIdempotent() {
        String owner = "owner@example.test";
        UUID card = UUID.randomUUID();
        var setup = new InitializeLimitRequest(card, new BigDecimal("5000.00"), new BigDecimal("1000.00"));
        var initialized = simulations.initialize(owner, "init-key", setup, "Bearer test");
        assertEquals(initialized, simulations.initialize(owner, "init-key", setup, "Bearer test"));
        verify(cards, times(1)).requireActiveCard(card.toString(), "Bearer test");

        var request = new CreateLimitRequest(card, new BigDecimal("7000.00"), RequestType.TEMPORARY, 7, "Demo");
        var pending = simulations.create(owner, "request-key", request);
        assertEquals("PENDING", pending.status());
        assertEquals(new BigDecimal("5000.00"), limits.summary(owner, card).creditLimit());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.create(owner, "second-key", request)).getStatusCode());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.create(owner, "request-key",
                        new CreateLimitRequest(card, new BigDecimal("8000.00"), RequestType.TEMPORARY, 7, "Demo")))
                .getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> limits.summary("other@example.test", card)).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> limits.request("other@example.test", pending.resourceId())).getStatusCode());

        UUID requestId = UUID.fromString(pending.resourceId());
        var approved = simulations.decide(owner, "decision-key", requestId, DecisionRequest.Decision.APPROVE);
        assertEquals("APPROVED", approved.status());
        assertEquals(approved, simulations.decide(owner, "decision-key", requestId, DecisionRequest.Decision.APPROVE));
        assertEquals(RequestStatus.APPROVED, limits.request(owner, pending.resourceId()).status());
        assertEquals(new BigDecimal("7000.00"), limits.summary(owner, card).creditLimit());
        assertEquals(new BigDecimal("6000.00"), limits.summary(owner, card).availableCredit());
        assertNotNull(limits.summary(owner, card).temporaryUntil());
        assertEquals(pending, simulations.create(owner, "request-key", request));

        var control = simulations.control(owner, "control-key", card, ControlType.ONLINE, false);
        assertEquals(control, simulations.control(owner, "control-key", card, ControlType.ONLINE, false));
        assertFalse(limits.summary(owner, card).controls().online());
        assertEquals(4, limits.history(owner, card, 0, 20).getTotalElements());
    }

    @Test
    void declinedRequestsDoNotChangeLimitAndCrossOwnerDecisionFails() {
        String owner = "declined@example.test";
        UUID card = UUID.randomUUID();
        simulations.initialize(owner, "init-decline", new InitializeLimitRequest(card,
                new BigDecimal("1000.00"), new BigDecimal("100.00")), "Bearer test");
        var created = simulations.create(owner, "request-decline", new CreateLimitRequest(card,
                new BigDecimal("2000.00"), RequestType.PERMANENT, null, "Demo"));
        UUID id = UUID.fromString(created.resourceId());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> simulations.decide("other@example.test", "other-key", id, DecisionRequest.Decision.APPROVE))
                .getStatusCode());
        assertEquals("DECLINED", simulations.decide(owner, "decline-key", id, DecisionRequest.Decision.DECLINE).status());
        assertEquals(new BigDecimal("1000.00"), limits.summary(owner, card).creditLimit());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.decide(owner, "other-decision", id, DecisionRequest.Decision.APPROVE)).getStatusCode());
    }

    @Test
    void failedOwnershipDoesNotInitializeAnAccount() {
        UUID card = UUID.randomUUID();
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND)).when(cards)
                .requireActiveCard(card.toString(), "Bearer test");
        assertThrows(ResponseStatusException.class, () -> simulations.initialize("denied@example.test", "invalid-card",
                new InitializeLimitRequest(card, new BigDecimal("500.00"), BigDecimal.ZERO), "Bearer test"));
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> limits.summary("denied@example.test", card)).getStatusCode());
    }
}
