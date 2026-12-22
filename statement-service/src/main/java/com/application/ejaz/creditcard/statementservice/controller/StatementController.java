package com.application.ejaz.creditcard.statementservice.controller;

import com.application.ejaz.creditcard.statementservice.dto.StatementDetailResponse;
import com.application.ejaz.creditcard.statementservice.dto.StatementResponse;
import com.application.ejaz.creditcard.statementservice.service.StatementDocumentService;
import com.application.ejaz.creditcard.statementservice.service.StatementService;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/statements")
public class StatementController {
    private final StatementService statements;
    private final StatementDocumentService documents;

    public StatementController(StatementService statements, StatementDocumentService documents) {
        this.statements = statements;
        this.documents = documents;
    }

    @GetMapping
    public Page<StatementResponse> list(Authentication authentication, @RequestParam(required = false) UUID cardId,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return statements.list(authentication.getName(), cardId, page, size);
    }

    @GetMapping("/{id}")
    public StatementDetailResponse get(Authentication authentication, @PathVariable String id) {
        return statements.get(authentication.getName(), id);
    }

    @GetMapping("/{id}/document")
    public ResponseEntity<byte[]> document(Authentication authentication, @PathVariable String id) throws IOException {
        byte[] document = documents.document(authentication.getName(), id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("simulated-statement.pdf").build().toString())
                .header("X-Content-Type-Options", "nosniff").body(document);
    }
}
