package com.application.ejaz.creditcard.cardservice.integration;

import com.application.ejaz.creditcard.cardservice.entity.CardType;

public interface CardProcessor {
    record IssuedCard(String reference, String lastFour) { }
    IssuedCard issue(CardType type);
    void activate(String reference);
    void freeze(String reference);
}
