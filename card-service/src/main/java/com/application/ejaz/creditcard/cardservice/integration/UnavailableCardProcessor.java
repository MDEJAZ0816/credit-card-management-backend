package com.application.ejaz.creditcard.cardservice.integration;

import com.application.ejaz.creditcard.cardservice.entity.CardType;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@Profile("!local")
public class UnavailableCardProcessor implements CardProcessor {
    private ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Card processor is not configured");
    }
    @Override public IssuedCard issue(CardType type) { throw unavailable(); }
    @Override public void activate(String reference) { throw unavailable(); }
    @Override public void freeze(String reference) { throw unavailable(); }
}
