package com.application.ejaz.creditcard.statementservice.repository;

import com.application.ejaz.creditcard.statementservice.entity.StatementDocumentAccess;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatementDocumentAccessRepository extends JpaRepository<StatementDocumentAccess, String> { }
