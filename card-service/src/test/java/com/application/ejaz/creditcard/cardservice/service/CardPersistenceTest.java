package com.application.ejaz.creditcard.cardservice.service;

import com.application.ejaz.creditcard.cardservice.dto.CommandResponse;
import com.application.ejaz.creditcard.cardservice.entity.CardStatus;
import com.application.ejaz.creditcard.cardservice.entity.CardType;
import com.application.ejaz.creditcard.cardservice.repository.CardLifecycleEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cards;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
@ActiveProfiles("local")
class CardPersistenceTest {
    @Autowired private CardService service;
    @Autowired private CardLifecycleEventRepository events;

    @Test
    void persistsAndReplaysLifecycleCommandsWithOwnerIsolation() {
        String owner = "owner@example.test";
        CommandResponse issued = service.issue(owner, "issue-key", CardType.VIRTUAL);
        assertEquals(issued, service.issue(owner, "issue-key", CardType.VIRTUAL));
        assertThrows(ResponseStatusException.class, () -> service.get("other@example.test", issued.cardId()));
        assertEquals(CardStatus.ACTIVE, service.activate(owner, issued.cardId(), "activate-key").status());
        assertEquals(CardStatus.BLOCKED, service.freeze(owner, issued.cardId(), "freeze-key").status());
        assertEquals(CardStatus.ACTIVE, service.activate(owner, issued.cardId(), "activate-key").status());
        assertEquals(CardStatus.BLOCKED, service.get(owner, issued.cardId()).status());
        assertEquals(3, events.count());
    }
}
