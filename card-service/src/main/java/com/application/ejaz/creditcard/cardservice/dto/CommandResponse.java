package com.application.ejaz.creditcard.cardservice.dto;

import com.application.ejaz.creditcard.cardservice.entity.CardStatus;

public record CommandResponse(String cardId, CardStatus status) { }
