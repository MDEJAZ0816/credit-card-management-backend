package com.application.ejaz.creditcard.customerservice.controller;

import com.application.ejaz.creditcard.customerservice.DTO.CustomerProfileRequest;
import com.application.ejaz.creditcard.customerservice.DTO.CustomerProfileResponse;
import com.application.ejaz.creditcard.customerservice.service.CustomerService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers/me")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // ==========================================
    // 1. CREATE CUSTOMER PROFILE
    // ==========================================

    @PostMapping
    public ResponseEntity<CustomerProfileResponse> createProfile(
            Authentication authentication,
            @Valid @RequestBody CustomerProfileRequest request
    ) {

        CustomerProfileResponse response =
                customerService.createProfile(
                        authentication.getName(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // ==========================================
    // 2. GET AUTHENTICATED CUSTOMER PROFILE
    // ==========================================

    @GetMapping
    public ResponseEntity<CustomerProfileResponse> getMyProfile(
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                customerService.getMyProfile(
                        authentication.getName()
                )
        );
    }

    // ==========================================
    // 3. UPDATE CUSTOMER PROFILE
    // ==========================================

    @PutMapping
    public ResponseEntity<CustomerProfileResponse> updateMyProfile(
            Authentication authentication,
            @Valid @RequestBody CustomerProfileRequest request
    ) {

        return ResponseEntity.ok(
                customerService.updateMyProfile(
                        authentication.getName(),
                        request
                )
        );
    }
}