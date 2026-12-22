package com.application.ejaz.creditcard.fraudservice.service;

import com.application.ejaz.creditcard.fraudservice.dto.FraudDtos.*;
import com.application.ejaz.creditcard.fraudservice.entity.AlertStatus;
import com.application.ejaz.creditcard.fraudservice.entity.CaseStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:fraud;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
@ActiveProfiles("local")
class FraudPersistenceTest {
    @Autowired private FraudSimulationService simulations;
    @Autowired private FraudService fraud;
    @MockitoBean private SyntheticTransactionClient transactions;

    @Test
    void denialCreatesUrgentCaseAndRecordsSimulatedDisposition() {
        String owner = "owner@example.test";
        UUID tx = UUID.randomUUID();
        UUID card = UUID.randomUUID();
        when(transactions.requireEligibleTransaction(tx, "Bearer test")).thenReturn(card);
        CommandResponse created = simulations.create(owner, "create", tx, "Bearer test");
        assertEquals(created, simulations.create(owner, "create", tx, "Bearer test"));
        verify(transactions, times(1)).requireEligibleTransaction(tx, "Bearer test");
        UUID alert = UUID.fromString(created.id());
        assertEquals(AlertStatus.CUSTOMER_ACTION_PENDING, fraud.alert(owner, alert).alert().status());
        assertNull(fraud.alert(owner, alert).fraudCase());

        CommandResponse denied = simulations.respond(owner, "response", alert, CustomerResponse.NOT_RECOGNIZED);
        assertEquals(denied, simulations.respond(owner, "response", alert, CustomerResponse.NOT_RECOGNIZED));
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.respond(owner, "response", alert, CustomerResponse.RECOGNIZED)).getStatusCode());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.respond(owner, "other-response", alert, CustomerResponse.RECOGNIZED)).getStatusCode());

        CaseResponse createdCase = fraud.alert(owner, alert).fraudCase();
        assertNotNull(createdCase);
        assertEquals("URGENT", createdCase.priority());
        assertEquals("NOT_PERFORMED", createdCase.protectiveAction());
        UUID caseId = UUID.fromString(createdCase.id());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.transition(owner, "invalid", caseId, CaseStatus.CONFIRMED)).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> simulations.transition("other@example.test", "other-case", caseId, CaseStatus.INVESTIGATING))
                .getStatusCode());
        simulations.transition(owner, "investigate", caseId, CaseStatus.INVESTIGATING);
        simulations.transition(owner, "confirm", caseId, CaseStatus.CONFIRMED);
        simulations.transition(owner, "close", caseId, CaseStatus.CLOSED);
        CaseResponse closed = fraud.alert(owner, alert).fraudCase();
        assertEquals(CaseStatus.CLOSED, closed.status());
        assertEquals(CaseStatus.CONFIRMED, closed.disposition());
        assertEquals(5, fraud.history(owner, alert, 0, 20).getTotalElements());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> fraud.alert("other@example.test", alert)).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> fraud.history("other@example.test", alert, 0, 20)).getStatusCode());
    }

    @Test
    void recognitionDoesNotCreateACaseAndSourceIsRequired() {
        String owner = "recognized@example.test";
        UUID tx = UUID.randomUUID();
        when(transactions.requireEligibleTransaction(tx, "Bearer test")).thenReturn(UUID.randomUUID());
        UUID alert = UUID.fromString(simulations.create(owner, "create-recognized", tx, "Bearer test").id());
        simulations.respond(owner, "recognize", alert, CustomerResponse.RECOGNIZED);
        assertNull(fraud.alert(owner, alert).fraudCase());
        assertEquals(2, fraud.history(owner, alert, 0, 20).getTotalElements());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.create(owner, "duplicate", tx, "Bearer test")).getStatusCode());

        UUID missing = UUID.randomUUID();
        when(transactions.requireEligibleTransaction(missing, "Bearer test"))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertThrows(ResponseStatusException.class,
                () -> simulations.create(owner, "failed-source", missing, "Bearer test")).getStatusCode());
        assertEquals(1, fraud.alerts(owner, 0, 20).getTotalElements());
    }
}
