package com.application.ejaz.creditcard.cardservice.integration;

import com.application.ejaz.creditcard.cardservice.entity.CardType;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
@Profile("local")
public class LocalCardProcessor implements CardProcessor {
    @Override public IssuedCard issue(CardType type) {
        return new IssuedCard("sim-" + UUID.randomUUID(), "0000");
    }
    @Override public void activate(String reference) { }
    @Override public void freeze(String reference) { }
}
