package com.application.ejaz.creditcard.transactionservice.service;

import com.application.ejaz.creditcard.transactionservice.dto.SimulateTransactionRequest;
import com.application.ejaz.creditcard.transactionservice.dto.SimulationResponse;
import com.application.ejaz.creditcard.transactionservice.entity.TransactionStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:transactions;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
@ActiveProfiles("local")
class TransactionPersistenceTest {
    @Autowired private SimulationService simulations;
    @Autowired private TransactionService transactions;
    @MockitoBean private CardOwnershipClient cards;

    @Test
    void persistsLifecycleAndEnforcesOwnershipAndIdempotency() {
        String owner = "owner@example.test";
        String card = "a18d4dd4-fbf9-4a56-aedb-35bc19750f88";
        SimulateTransactionRequest request = new SimulateTransactionRequest(card, "Test Store", new BigDecimal("12.50"), "USD");
        SimulationResponse created = simulations.create(owner, "create-key", request, "Bearer test");
        assertEquals(created, simulations.create(owner, "create-key", request, "Bearer test"));
        verify(cards, times(1)).requireActiveCard(card, "Bearer test");
        assertThrows(ResponseStatusException.class, () -> simulations.create(owner, "create-key",
                new SimulateTransactionRequest(card, "Test Store", new BigDecimal("13.00"), "USD"), "Bearer test"));
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> transactions.get("other@example.test", created.transactionId())).getStatusCode());

        assertEquals(TransactionStatus.POSTED,
                simulations.transition(owner, created.transactionId(), "post-key", TransactionStatus.POSTED).status());
        assertEquals(TransactionStatus.POSTED,
                simulations.transition(owner, created.transactionId(), "post-key", TransactionStatus.POSTED).status());
        assertEquals(2, transactions.get(owner, created.transactionId()).history().size());
        assertEquals(1, transactions.search(owner, card, TransactionStatus.POSTED, "store",
                null, null, 0, 20).getTotalElements());
        assertEquals(0, transactions.search("other@example.test", null, null, null,
                null, null, 0, 20).getTotalElements());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.transition(owner, created.transactionId(), "reverse-key", TransactionStatus.REVERSED))
                .getStatusCode());
    }

    @Test
    void rejectsTransactionWhenCardOwnershipCheckFails() {
        String card = "b18d4dd4-fbf9-4a56-aedb-35bc19750f88";
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND)).when(cards).requireActiveCard(card, "Bearer test");
        assertThrows(ResponseStatusException.class, () -> simulations.create("other@example.test", "invalid-card",
                new SimulateTransactionRequest(card, "Store", new BigDecimal("1.00"), "EUR"), "Bearer test"));
    }
}
