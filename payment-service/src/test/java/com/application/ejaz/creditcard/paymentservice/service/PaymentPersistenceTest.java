package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.dto.SimulatePaymentRequest;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentStatus;
import com.application.ejaz.creditcard.paymentservice.entity.SimulationScenario;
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
        "spring.datasource.url=jdbc:h2:mem:payments;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
@ActiveProfiles("local")
class PaymentPersistenceTest {
    @Autowired private SimulationService simulations;
    @Autowired private PaymentService payments;
    @MockitoBean private CardOwnershipClient cards;

    @Test
    void persistsIdempotentPendingPaymentAndReconcilesOnce() {
        String owner = "owner@example.test";
        UUID cardId = UUID.randomUUID();
        var request = new SimulatePaymentRequest(cardId, new BigDecimal("12.50"), "USD",
                SimulationScenario.TIMEOUT_THEN_SUCCESS);
        var created = simulations.create(owner, "payment-1", request, "Bearer test");
        assertTrue(created.simulated());
        assertEquals(PaymentStatus.PENDING, created.status());
        assertEquals(created, simulations.create(owner, "payment-1", request, "Bearer test"));
        verify(cards, times(1)).requirePayableCard(cardId.toString(), "Bearer test");
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.create(owner, "payment-1", new SimulatePaymentRequest(cardId,
                        new BigDecimal("13.00"), "USD", SimulationScenario.TIMEOUT_THEN_SUCCESS),
                        "Bearer test")).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> payments.get("other@example.test", created.id())).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> simulations.reconcile("other@example.test", created.id())).getStatusCode());
        assertEquals(PaymentStatus.SUCCEEDED, simulations.reconcile(owner, created.id()).status());
        assertEquals(PaymentStatus.SUCCEEDED, simulations.reconcile(owner, created.id()).status());
        assertEquals(2, payments.get(owner, created.id()).history().size());
        assertEquals(0, payments.list("other@example.test", 0, 20).getTotalElements());
    }

    @Test
    void failedOwnershipCheckDoesNotCreatePayment() {
        UUID cardId = UUID.randomUUID();
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND)).when(cards)
                .requirePayableCard(cardId.toString(), "Bearer test");
        assertThrows(ResponseStatusException.class, () -> simulations.create("denied@example.test", "payment-2",
                new SimulatePaymentRequest(cardId, BigDecimal.ONE, "USD", SimulationScenario.SUCCESS), "Bearer test"));
        assertEquals(0, payments.list("denied@example.test", 0, 20).getTotalElements());
    }
}
