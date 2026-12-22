package com.application.ejaz.creditcard.transactionservice.dto;

import com.application.ejaz.creditcard.transactionservice.entity.TransactionStatus;

public record SimulationResponse(String transactionId, TransactionStatus status, boolean simulated) { }
