package com.application.ejaz.creditcard.statementservice.repository;

import com.application.ejaz.creditcard.statementservice.entity.StatementLine;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StatementLineRepository extends JpaRepository<StatementLine, String> {
    List<StatementLine> findByStatementIdOrderByLineNumberAsc(String statementId);
}
