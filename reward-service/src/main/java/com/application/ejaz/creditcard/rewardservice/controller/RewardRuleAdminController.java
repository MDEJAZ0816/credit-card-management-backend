package com.application.ejaz.creditcard.rewardservice.controller;

import com.application.ejaz.creditcard.rewardservice.DTO.RewardRuleRequest;
import com.application.ejaz.creditcard.rewardservice.DTO.RewardRuleResponse;
import com.application.ejaz.creditcard.rewardservice.service.RewardRuleAdminService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rewards/admin/rules")
public class RewardRuleAdminController {

    private final RewardRuleAdminService ruleAdminService;

    public RewardRuleAdminController(
            RewardRuleAdminService ruleAdminService
    ) {
        this.ruleAdminService = ruleAdminService;
    }

    // ==========================================
    // ADMIN: CREATE REWARD RULE
    // ==========================================

    @PostMapping
    public ResponseEntity<RewardRuleResponse> createRule(
            @Valid @RequestBody RewardRuleRequest request
    ) {

        RewardRuleResponse response =
                ruleAdminService.createRule(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // ==========================================
    // ADMIN: LIST ALL REWARD RULES
    // ==========================================

    @GetMapping
    public ResponseEntity<List<RewardRuleResponse>> getAllRules() {

        return ResponseEntity.ok(
                ruleAdminService.getAllRules()
        );
    }
}