package com.application.ejaz.creditcard.transactionservice.dto;

import com.application.ejaz.creditcard.transactionservice.entity.CardTransaction;
import com.application.ejaz.creditcard.transactionservice.entity.TransactionStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(String id, String cardId, String merchant, BigDecimal amount, String currency,
                                  TransactionStatus status, Instant authorizedAt, Instant postedAt, boolean simulated) {
    public static TransactionResponse from(CardTransaction transaction) {
        return new TransactionResponse(transaction.getId(), transaction.getCardId(), transaction.getMerchant(),
                transaction.getAmount(), transaction.getCurrency(), transaction.getStatus(),
                transaction.getAuthorizedAt(), transaction.getPostedAt(), true);
    }
}
