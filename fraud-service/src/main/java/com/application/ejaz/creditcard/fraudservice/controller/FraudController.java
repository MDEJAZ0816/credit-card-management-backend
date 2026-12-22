package com.application.ejaz.creditcard.fraudservice.controller;

import com.application.ejaz.creditcard.fraudservice.dto.FraudDtos.*;
import com.application.ejaz.creditcard.fraudservice.service.FraudService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/fraud")
public class FraudController {
    private final FraudService fraud;

    public FraudController(FraudService fraud) { this.fraud = fraud; }

    @GetMapping("/alerts")
    public Page<AlertResponse> alerts(Authentication authentication,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return fraud.alerts(authentication.getName(), page, size);
    }

    @GetMapping("/alerts/{id}")
    public AlertDetail alert(Authentication authentication, @PathVariable UUID id) {
        return fraud.alert(authentication.getName(), id);
    }

    @GetMapping("/alerts/{id}/history")
    public Page<HistoryResponse> history(Authentication authentication, @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return fraud.history(authentication.getName(), id, page, size);
    }
}
