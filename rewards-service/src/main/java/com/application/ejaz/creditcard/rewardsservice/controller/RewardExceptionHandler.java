package com.application.ejaz.creditcard.rewardsservice.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RewardExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(RewardExceptionHandler.class);

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflict(DataIntegrityViolationException exception) {
        log.warn("Rewards persistence conflict");
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "The operation conflicts with an existing or concurrent request. Retry with the same idempotency key.");
        problem.setProperty("code", "REWARD_CONFLICT");
        return problem;
    }
}
