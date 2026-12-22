package com.application.ejaz.creditcard.fraudservice.service;

import com.application.ejaz.creditcard.fraudservice.dto.FraudDtos.*;
import com.application.ejaz.creditcard.fraudservice.entity.FraudAlert;
import com.application.ejaz.creditcard.fraudservice.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

@Service
public class FraudService {
    private final FraudAlertRepository alerts;
    private final FraudCaseRepository cases;
    private final FraudHistoryRepository history;

    public FraudService(FraudAlertRepository alerts, FraudCaseRepository cases, FraudHistoryRepository history) {
        this.alerts = alerts;
        this.cases = cases;
        this.history = history;
    }

    @Transactional(readOnly = true)
    public Page<AlertResponse> alerts(String owner, int page, int size) {
        return alerts.findByOwner(owner, pagination(page, size, "createdAt")).map(AlertResponse::from);
    }

    @Transactional(readOnly = true)
    public AlertDetail alert(String owner, UUID id) {
        FraudAlert alert = ownedAlert(owner, id);
        CaseResponse fraudCase = cases.findByAlertIdAndOwner(alert.getId(), owner)
                .map(CaseResponse::from).orElse(null);
        return new AlertDetail(AlertResponse.from(alert), fraudCase, true);
    }

    @Transactional(readOnly = true)
    public Page<HistoryResponse> history(String owner, UUID id, int page, int size) {
        FraudAlert alert = ownedAlert(owner, id);
        return history.findByAlertId(alert.getId(), pagination(page, size, "occurredAt"))
                .map(HistoryResponse::from);
    }

    private FraudAlert ownedAlert(String owner, UUID id) {
        return alerts.findByIdAndOwner(id.toString(), owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Alert not found"));
    }

    private static PageRequest pagination(int page, int size, String timestamp) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        }
        return PageRequest.of(page, size, Sort.by(Sort.Order.desc(timestamp), Sort.Order.desc("id")));
    }
}
