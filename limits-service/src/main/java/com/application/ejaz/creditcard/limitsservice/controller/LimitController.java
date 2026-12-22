package com.application.ejaz.creditcard.limitsservice.controller;

import com.application.ejaz.creditcard.limitsservice.dto.LimitHistoryResponse;
import com.application.ejaz.creditcard.limitsservice.dto.LimitRequestResponse;
import com.application.ejaz.creditcard.limitsservice.dto.LimitSummaryResponse;
import com.application.ejaz.creditcard.limitsservice.service.LimitService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/limits")
public class LimitController {
    private final LimitService limits;

    public LimitController(LimitService limits) {
        this.limits = limits;
    }

    @GetMapping("/cards/{cardId}")
    public LimitSummaryResponse summary(Authentication authentication, @PathVariable UUID cardId) {
        return limits.summary(authentication.getName(), cardId);
    }

    @GetMapping("/cards/{cardId}/history")
    public Page<LimitHistoryResponse> history(Authentication authentication, @PathVariable UUID cardId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return limits.history(authentication.getName(), cardId, page, size);
    }

    @GetMapping("/requests")
    public Page<LimitRequestResponse> requests(Authentication authentication,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return limits.requests(authentication.getName(), page, size);
    }

    @GetMapping("/requests/{id}")
    public LimitRequestResponse request(Authentication authentication, @PathVariable UUID id) {
        return limits.request(authentication.getName(), id.toString());
    }
}
