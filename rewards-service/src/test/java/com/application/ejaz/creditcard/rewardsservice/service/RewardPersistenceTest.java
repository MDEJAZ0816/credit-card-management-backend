package com.application.ejaz.creditcard.rewardsservice.service;

import com.application.ejaz.creditcard.rewardsservice.dto.RewardDtos.*;
import com.application.ejaz.creditcard.rewardsservice.entity.RewardEntry;
import com.application.ejaz.creditcard.rewardsservice.repository.RewardEntryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:rewards;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
@ActiveProfiles("local")
class RewardPersistenceTest {
    @Autowired private RewardSimulationService simulations;
    @Autowired private RewardService rewards;
    @Autowired private RewardEntryRepository entries;
    @MockitoBean private SyntheticSourceClient source;

    @Test
    void accrualAndRedemptionAreOwnerScopedAndIdempotent() {
        String owner = "owner@example.test";
        UUID card = UUID.randomUUID();
        UUID transaction = UUID.randomUUID();
        simulations.initialize(owner, "init", card, "Bearer test");
        when(source.pointsFor(card.toString(), transaction.toString(), "Bearer test")).thenReturn(150L);
        AccrualRequest request = new AccrualRequest(card, transaction);
        CommandResponse accrued = simulations.accrue(owner, "accrue", request, "Bearer test");
        assertEquals(accrued, simulations.accrue(owner, "accrue", request, "Bearer test"));
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.accrue(owner, "different-key", request, "Bearer test")).getStatusCode());
        assertEquals(150, rewards.balance(owner, card).availablePoints());
        CommandResponse redeemed = simulations.redeem(owner, "redeem", new RedemptionRequest(card, CatalogueItem.SAMPLE_DONATION));
        assertEquals(redeemed, simulations.redeem(owner, "redeem", new RedemptionRequest(card, CatalogueItem.SAMPLE_DONATION)));
        assertEquals(50, rewards.balance(owner, card).availablePoints());
        assertEquals(2, rewards.ledger(owner, card, 0, 20).getTotalElements());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> simulations.reverse(owner, "reverse", card, UUID.fromString(accrued.id()))).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> rewards.balance("other@example.test", card)).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> simulations.redeem("other@example.test", "other", new RedemptionRequest(card, CatalogueItem.SAMPLE_DONATION)))
                .getStatusCode());
    }

    @Test
    void expiryIsExcludedBeforeProcessingAndRecordedOnlyOnce() {
        String owner = "expiry@example.test";
        UUID card = UUID.randomUUID();
        CommandResponse account = simulations.initialize(owner, "expiry-init", card, "Bearer test");
        entries.save(RewardEntry.accrual(account.id(), UUID.randomUUID().toString(), 200,
                Instant.now().minusSeconds(366L * 86400)));
        assertEquals(0, rewards.balance(owner, card).availablePoints());
        assertEquals(1, rewards.ledger(owner, card, 0, 20).getTotalElements());
        CommandResponse result = simulations.expire(owner, "expiry", card);
        assertEquals(result, simulations.expire(owner, "expiry", card));
        simulations.expire(owner, "expiry-again", card);
        assertEquals(2, rewards.ledger(owner, card, 0, 20).getTotalElements());
        assertEquals(0, rewards.balance(owner, card).availablePoints());
    }
}
