package com.application.ejaz.creditcard.statementservice.DTO;

import com.application.ejaz.creditcard.statementservice.entity.CreditCardStatement;
import com.application.ejaz.creditcard.statementservice.entity.StatementTransaction;

import java.util.List;

public record StatementDetailResponse(

        CreditCardStatementResponse statement,
        List<StatementTransactionResponse> transactions

) {

    public static StatementDetailResponse from(
            CreditCardStatement statement,
            List<StatementTransaction> transactions
    ) {

        List<StatementTransactionResponse> transactionResponses =
                transactions.stream()
                        .map(StatementTransactionResponse::from)
                        .toList();

        return new StatementDetailResponse(
                CreditCardStatementResponse.from(statement),
                transactionResponses
        );
    }
}