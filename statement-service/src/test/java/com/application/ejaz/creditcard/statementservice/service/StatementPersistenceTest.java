package com.application.ejaz.creditcard.statementservice.service;

import com.application.ejaz.creditcard.statementservice.dto.SimulateStatementRequest;
import com.application.ejaz.creditcard.statementservice.entity.LineType;
import com.application.ejaz.creditcard.statementservice.repository.StatementDocumentAccessRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:statements;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
@ActiveProfiles("local")
class StatementPersistenceTest {
    @Autowired private SimulationService simulations;
    @Autowired private StatementService statements;
    @Autowired private StatementDocumentService documents;
    @Autowired private StatementDocumentAccessRepository access;
    @MockitoBean private CardOwnershipClient cards;

    @Test
    void persistsSnapshotCalculationsAndOwnerScopedIdempotency() {
        UUID card = UUID.randomUUID();
        var request = new SimulateStatementRequest(card, LocalDate.parse("2026-09-01"), LocalDate.parse("2026-10-01"),
                "USD", new BigDecimal("100.00"), List.of(
                    line("2026-09-05", LineType.PURCHASE, "Purchase", "20.00"),
                    line("2026-09-06", LineType.FEE, "Fee", "1.00"),
                    line("2026-09-07", LineType.INTEREST, "Interest", "2.00"),
                    line("2026-09-08", LineType.CREDIT, "Credit", "3.00"),
                    line("2026-09-09", LineType.PAYMENT, "Payment", "10.00")));
        var created = simulations.create("owner@example.test", "snapshot-1", request, "Bearer test");
        assertTrue(created.statement().simulated());
        assertEquals(new BigDecimal("110.00"), created.statement().closingBalance());
        assertEquals(new BigDecimal("11.00"), created.statement().minimumDue());
        assertEquals(LocalDate.parse("2026-10-22"), created.statement().dueDate());
        assertEquals(created, simulations.create("owner@example.test", "snapshot-1", request, "Bearer test"));
        verify(cards, times(1)).requireOwnedCard(card.toString(), "Bearer test");
        var different = new SimulateStatementRequest(card, request.cycleStart(), request.cycleEnd(), "USD",
                new BigDecimal("99.00"), request.lines());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.create("owner@example.test", "snapshot-1", different, "Bearer test")).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> statements.get("other@example.test", created.statement().id())).getStatusCode());
        assertEquals(0, statements.list("other@example.test", null, 0, 20).getTotalElements());
    }

    @Test
    void cycleEndIsExclusiveAndCardFailureDoesNotPersist() {
        UUID card = UUID.randomUUID();
        var request = new SimulateStatementRequest(card, LocalDate.parse("2026-09-01"), LocalDate.parse("2026-10-01"),
                "USD", BigDecimal.ZERO, List.of(line("2026-10-01", LineType.PURCHASE, "Outside", "1.00")));
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> simulations.create("denied@example.test", "bad-cycle", request, "Bearer test")).getStatusCode());
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND)).when(cards)
                .requireOwnedCard(card.toString(), "Bearer test");
        var valid = new SimulateStatementRequest(card, request.cycleStart(), request.cycleEnd(), "USD", BigDecimal.ZERO, List.of());
        assertThrows(ResponseStatusException.class,
                () -> simulations.create("denied@example.test", "unknown-card", valid, "Bearer test"));
        assertEquals(0, statements.list("denied@example.test", null, 0, 20).getTotalElements());
    }

    @Test
    void pdfContainsAllLinesAndAuditsOnlyAuthorizedAccess() throws IOException {
        var items = new ArrayList<SimulateStatementRequest.Line>();
        for (int i = 0; i < 100; i++) {
            items.add(line("2026-09-10", LineType.PURCHASE, "Item " + i, "0.01"));
        }
        var request = new SimulateStatementRequest(UUID.randomUUID(), LocalDate.parse("2026-09-01"),
                LocalDate.parse("2026-10-01"), "USD", BigDecimal.ZERO, items);
        var created = simulations.create("pdf@example.test", "pdf-key", request, "Bearer test");
        long before = access.count();
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> documents.document("other@example.test", created.statement().id())).getStatusCode());
        assertEquals(before, access.count());
        byte[] pdf = documents.document("pdf@example.test", created.statement().id());
        assertEquals(before + 1, access.count());
        try (var document = Loader.loadPDF(pdf)) {
            assertTrue(document.getNumberOfPages() > 1);
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("SIMULATED STATEMENT"));
            assertTrue(text.contains("Item 0"));
            assertTrue(text.contains("Item 99"));
        }
    }

    private static SimulateStatementRequest.Line line(String date, LineType type, String description, String amount) {
        return new SimulateStatementRequest.Line(LocalDate.parse(date), type, description, new BigDecimal(amount));
    }
}
