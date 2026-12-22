package com.application.ejaz.creditcard.statementservice.entity;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "statement_document_access")
@NoArgsConstructor
public class StatementDocumentAccess {
    @Id @Column(length = 36) private String id;
    @Column(name = "statement_id", nullable = false, length = 36) private String statementId;
    @Column(name = "accessed_at", nullable = false) private Instant accessedAt;

    public StatementDocumentAccess(String statementId) {
        id = UUID.randomUUID().toString();
        this.statementId = statementId;
        accessedAt = Instant.now();
    }
}
