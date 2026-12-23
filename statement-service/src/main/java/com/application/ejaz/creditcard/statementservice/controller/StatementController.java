package com.application.ejaz.creditcard.statementservice.controller;

import com.application.ejaz.creditcard.statementservice.DTO.CreditCardStatementResponse;
import com.application.ejaz.creditcard.statementservice.DTO.StatementDetailResponse;
import com.application.ejaz.creditcard.statementservice.DTO.StatementGenerationRequest;
import com.application.ejaz.creditcard.statementservice.service.StatementGenerationService;
import com.application.ejaz.creditcard.statementservice.service.StatementQueryService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/statements")
public class StatementController {

    private final StatementGenerationService generationService;
    private final StatementQueryService queryService;

    public StatementController(
            StatementGenerationService generationService,
            StatementQueryService queryService
    ) {
        this.generationService = generationService;
        this.queryService = queryService;
    }

    // 1. Generate a new statement
    @PostMapping
    public ResponseEntity<CreditCardStatementResponse> generateStatement(
            Authentication authentication,
            @Valid @RequestBody StatementGenerationRequest request
    ) {

        CreditCardStatementResponse response =
                generationService.generateStatement(
                        authentication.getName(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. Retrieve all statements belonging to the customer
    @GetMapping
    public ResponseEntity<List<CreditCardStatementResponse>> getMyStatements(
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                queryService.getMyStatements(
                        authentication.getName()
                )
        );
    }

    // 3. Retrieve statements for a specific card
    @GetMapping("/cards/{cardId}")
    public ResponseEntity<List<CreditCardStatementResponse>> getStatementsByCard(
            Authentication authentication,
            @PathVariable String cardId
    ) {

        return ResponseEntity.ok(
                queryService.getStatementsByCard(
                        authentication.getName(),
                        cardId
                )
        );
    }

    // 4. Retrieve a statement summary by ID
    @GetMapping("/{statementId}")
    public ResponseEntity<CreditCardStatementResponse> getStatementById(
            Authentication authentication,
            @PathVariable String statementId
    ) {

        return ResponseEntity.ok(
                queryService.getStatementById(
                        authentication.getName(),
                        statementId
                )
        );
    }

    // 5. Retrieve a statement with its transactions
    @GetMapping("/{statementId}/details")
    public ResponseEntity<StatementDetailResponse> getStatementDetails(
            Authentication authentication,
            @PathVariable String statementId
    ) {

        return ResponseEntity.ok(
                queryService.getStatementDetails(
                        authentication.getName(),
                        statementId
                )
        );
    }
}